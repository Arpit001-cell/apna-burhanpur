package com.apnaburhanpur.service;

import com.apnaburhanpur.exception.ApiException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/** Sends and checks phone OTPs through Twilio Verify v2. */
@Service
@Slf4j
public class TwilioVerifyService {

    private static final String VERIFY_BASE_URL = "https://verify.twilio.com/v2";
    private static final long RESEND_COOLDOWN_SECONDS = 30;

    private final String accountSid;
    private final String authToken;
    private final String serviceSid;
    private final RestClient client;
    private final ConcurrentHashMap<String, Instant> lastSentAt = new ConcurrentHashMap<>();

    public TwilioVerifyService(
            @Value("${app.twilio.account-sid:}") String accountSid,
            @Value("${app.twilio.auth-token:}") String authToken,
            @Value("${app.twilio.verify-service-sid:}") String serviceSid) {
        this.accountSid = accountSid == null ? "" : accountSid.trim();
        this.authToken = authToken == null ? "" : authToken.trim();
        this.serviceSid = serviceSid == null ? "" : serviceSid.trim();
        this.client = RestClient.builder()
                .baseUrl(VERIFY_BASE_URL)
                .defaultHeaders(headers -> headers.setBasicAuth(this.accountSid, this.authToken))
                .build();
    }

    public boolean isConfigured() {
        return !accountSid.isBlank() && !authToken.isBlank()
                && serviceSid.matches("^VA[0-9a-fA-F]{32}$");
    }

    public synchronized void sendSmsOtp(String indianMobile) {
        requireConfigured();
        String to = toE164(indianMobile);
        Instant now = Instant.now();
        Instant previous = lastSentAt.get(to);
        if (previous != null && previous.plusSeconds(RESEND_COOLDOWN_SECONDS).isAfter(now)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "30 second baad dobara OTP maangein");
        }

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("To", to);
        form.add("Channel", "sms");
        try {
            Map<?, ?> response = client.post()
                    .uri("/Services/{serviceSid}/Verifications", serviceSid)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(Map.class);
            String status = response == null ? null : String.valueOf(response.get("status"));
            if (!"pending".equalsIgnoreCase(status)) {
                log.warn("Twilio Verify start returned unexpected status: {}", status);
                throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                        "OTP service abhi OTP send nahi kar payi. Thodi der baad try karein.");
            }
            lastSentAt.put(to, now);
            lastSentAt.entrySet().removeIf(e -> e.getValue().plusSeconds(3600).isBefore(now));
        } catch (RestClientResponseException e) {
            log.warn("Twilio Verify send failed with HTTP {}", e.getStatusCode().value());
            throw mapTwilioError(e, false);
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            log.error("Twilio Verify send request failed", e);
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Twilio se OTP nahi bhej paye. Credentials aur internet check karein.");
        }
    }

    public void checkSmsOtp(String indianMobile, String code) {
        requireConfigured();
        if (code == null || !code.matches("\\d{4,10}")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "OTP sahi format mein likhein");
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("To", toE164(indianMobile));
        form.add("Code", code);
        try {
            Map<?, ?> response = client.post()
                    .uri("/Services/{serviceSid}/VerificationCheck", serviceSid)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(Map.class);
            String status = response == null ? null : String.valueOf(response.get("status"));
            if (!"approved".equalsIgnoreCase(status)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Galat ya expire OTP. Dobara try karein.");
            }
            lastSentAt.remove(toE164(indianMobile));
        } catch (RestClientResponseException e) {
            log.warn("Twilio Verify check failed with HTTP {}", e.getStatusCode().value());
            throw mapTwilioError(e, true);
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            log.error("Twilio Verify check request failed", e);
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "OTP verify nahi ho paya. Thodi der baad try karein.");
        }
    }

    private void requireConfigured() {
        if (!isConfigured()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Twilio Verify configure nahi hai. Admin se Twilio credentials aur Verify Service SID set karwayein.");
        }
    }

    private String toE164(String mobile) {
        if (mobile == null || !mobile.matches("^[6-9]\\d{9}$")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Sahi 10 digit Indian mobile number likhein");
        }
        return "+91" + mobile;
    }

    private ApiException mapTwilioError(RestClientResponseException e, boolean checkingCode) {
        int status = e.getStatusCode().value();
        if (status == 429) {
            return new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "Bahut zyada OTP requests. Thodi der baad try karein.");
        }
        if (checkingCode && (status == 400 || status == 404)) {
            return new ApiException(HttpStatus.BAD_REQUEST,
                    "Galat ya expire OTP. Naya OTP maangein.");
        }
        if (status == 401 || status == 403) {
            return new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Twilio credentials ya account permissions check karein.");
        }
        log.debug("Twilio Verify response body: {}", e.getResponseBodyAsString());
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                "Twilio Verify request fail hui. Service SID, account aur trial restrictions check karein.");
    }
}
