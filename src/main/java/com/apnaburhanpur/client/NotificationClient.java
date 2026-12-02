package com.apnaburhanpur.client;

import com.apnaburhanpur.exception.ApiException;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Calls notification-service (POST /internal/sms/otp). Turns every failure into a clear ApiException,
 * so the main app never crashes when the service is down.
 */
@Component
@Slf4j
public class NotificationClient {

    private static final Pattern ERROR_FIELD = Pattern.compile("\"error\"\\s*:\\s*\"([^\"]*)\"");

    private final boolean enabled;
    private final RestClient restClient;

    public NotificationClient(@Value("${app.notification.enabled:false}") boolean enabled,
                              @Value("${app.notification.url:http://127.0.0.1:8082}") String baseUrl,
                              @Value("${app.notification.api-key:}") String apiKey,
                              @Value("${app.notification.connect-timeout-ms:2000}") long connectTimeoutMs,
                              @Value("${app.notification.read-timeout-ms:20000}") long readTimeoutMs) {
        this.enabled = enabled;
        if (enabled && (apiKey == null || apiKey.isBlank())) {
            throw new IllegalStateException("app.notification.enabled=true hai par app.notification.api-key khali hai");
        }
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(connectTimeoutMs)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofMillis(readTimeoutMs));
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .defaultHeader("X-Internal-Api-Key", apiKey == null ? "" : apiKey)
                .build();
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void sendOtp(String mobile, String otp, String clientIp) {
        try {
            restClient.post()
                    .uri("/internal/sms/otp")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("mobile", mobile, "otp", otp, "clientIp", clientIp == null ? "" : clientIp))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException e) {
            int status = e.getStatusCode().value();
            String msg = errorMessage(e.getResponseBodyAsString());
            log.warn("notification-service returned HTTP {}: {}", status, msg);
            if (status == 429) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                        msg != null ? msg : "Bahut zyada OTP requests. Thodi der baad try karein.");
            }
            if (status == 401 || status == 403) {
                throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                        "SMS service config mein gadbad hai (API key). Admin se sampark karein.");
            }
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    msg != null ? msg : "SMS abhi nahi bhej paye, thodi der baad try karein.");
        } catch (ResourceAccessException e) {
            log.warn("notification-service unreachable: {}", e.getMessage());
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "SMS service abhi band hai. Thodi der baad try karein.");
        } catch (RestClientException e) {
            log.warn("notification-service call failed: {}", e.getMessage());
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "SMS abhi nahi bhej paye, thodi der baad try karein.");
        }
    }

    private static String errorMessage(String body) {
        if (body == null) {
            return null;
        }
        Matcher m = ERROR_FIELD.matcher(body);
        return m.find() ? m.group(1) : null;
    }
}
