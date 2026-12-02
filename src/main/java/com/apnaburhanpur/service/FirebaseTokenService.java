package com.apnaburhanpur.service;

import com.apnaburhanpur.exception.ApiException;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.PublicKey;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Firebase Phone Auth ka ID token verify karta hai (Google ki public keys se) aur phone number nikalta hai. */
@Service
@Slf4j
public class FirebaseTokenService {

    private static final String CERT_URL =
            "https://www.googleapis.com/robot/v1/metadata/x509/securetoken@system.gserviceaccount.com";
    private static final Pattern KID = Pattern.compile("\"kid\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern CERT = Pattern.compile(
            "\"([^\"]+)\"\\s*:\\s*\"(-----BEGIN CERTIFICATE-----.*?-----END CERTIFICATE-----(?:\\\\n)?)\"", Pattern.DOTALL);

    @Value("${app.firebase.project-id:}")
    private String projectId;
    @Value("${app.firebase.api-key:}")
    private String apiKey;
    @Value("${app.firebase.auth-domain:}")
    private String authDomain;
    @Value("${app.firebase.app-id:}")
    private String appId;

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private volatile Map<String, PublicKey> keys = Map.of();
    private volatile long fetchedAt = 0;

    public boolean isEnabled() {
        return !projectId.isBlank() && !apiKey.isBlank();
    }

    /** Frontend ko batane ke liye (ye keys public hoti hain). */
    public Map<String, String> webConfig() {
        return Map.of("apiKey", apiKey, "authDomain", authDomain, "projectId", projectId, "appId", appId);
    }

    /** Token sahi ho to 10 digit mobile number lautata hai. */
    public String verifyAndGetMobile(String idToken) {
        if (!isEnabled()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Firebase login chalu nahi hai");
        }
        if (idToken == null || idToken.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Login token nahi mila");
        }
        try {
            String[] parts = idToken.split("\\.");
            if (parts.length != 3) {
                throw new IllegalArgumentException("bad token");
            }
            String header = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
            Matcher m = KID.matcher(header);
            if (!m.find()) {
                throw new IllegalArgumentException("no kid");
            }
            PublicKey key = keyFor(m.group(1));
            Claims c = Jwts.parser().verifyWith(key)
                    .requireIssuer("https://securetoken.google.com/" + projectId)
                    .requireAudience(projectId)
                    .build().parseSignedClaims(idToken).getPayload();
            String phone = c.get("phone_number", String.class);
            if (phone == null || !phone.matches("^\\+91[6-9]\\d{9}$")) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Sirf Indian (+91) mobile number chalega");
            }
            return phone.substring(3);
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Firebase token reject: {}", e.toString());
            throw new ApiException(HttpStatus.UNAUTHORIZED, "OTP verify nahi hua, dobara try karein");
        }
    }

    private PublicKey keyFor(String kid) throws Exception {
        boolean stale = System.currentTimeMillis() - fetchedAt > 3_600_000L;
        if (stale || !keys.containsKey(kid)) {
            refreshKeys();
        }
        PublicKey k = keys.get(kid);
        if (k == null) {
            throw new IllegalArgumentException("unknown kid");
        }
        return k;
    }

    private synchronized void refreshKeys() throws Exception {
        HttpResponse<String> res = http.send(
                HttpRequest.newBuilder(URI.create(CERT_URL)).timeout(Duration.ofSeconds(10)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() != 200) {
            throw new IllegalStateException("cert fetch " + res.statusCode());
        }
        Map<String, PublicKey> fresh = new HashMap<>();
        CertificateFactory cf = CertificateFactory.getInstance("X.509");
        Matcher m = CERT.matcher(res.body());
        while (m.find()) {
            String pem = m.group(2).replace("\\n", "\n");
            X509Certificate cert = (X509Certificate) cf.generateCertificate(
                    new ByteArrayInputStream(pem.getBytes(StandardCharsets.UTF_8)));
            fresh.put(m.group(1), cert.getPublicKey());
        }
        if (fresh.isEmpty()) {
            throw new IllegalStateException("no certs parsed");
        }
        keys = fresh;
        fetchedAt = System.currentTimeMillis();
    }
}
