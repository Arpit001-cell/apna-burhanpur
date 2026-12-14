package com.apnaburhanpur.service;

import com.apnaburhanpur.exception.ApiException;

import tools.jackson.databind.JsonNode;

import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;


/**
 * Server-side integration with DiOTP.
 * The API key is read only from the server environment.
 */
@Service
public class DiOtpService {

    private static final String BASE_URL = "https://api-diotp.diorbit.com/v1";

    private final String apiKey;
    private final RestClient client;

    public DiOtpService(@Value("${diotp.api-key:}") String apiKey) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.client = RestClient.builder()
                .baseUrl(BASE_URL)
                .defaultHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    public String sendOtp(String mobile) {
        requireConfigured();

        if (mobile == null || !mobile.matches("^[6-9]\\d{9}$")) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Sahi 10 digit Indian mobile number likhein");
        }

        try {
            JsonNode response = client.post()
                    .uri("/otp/send")
                    .headers(h -> {
                        h.setBearerAuth(apiKey);
                        h.set("Idempotency-Key", UUID.randomUUID().toString());
                    })
                    .body(Map.of(
                            "to", mobile,
                            "country_code", 91,
                            "channel", "sms",
                            "purpose", "login"
                    ))
                    .retrieve()
                    .body(JsonNode.class);

            String requestId = response == null ? null : response.path("request_id").asText(null);
            if (requestId == null || requestId.isBlank()) {
                throw new ApiException(HttpStatus.BAD_GATEWAY,
                        "DiOTP se valid request ID nahi mila");
            }
            return requestId;

        } catch (RestClientResponseException ex) {
            throw mapError(ex, false);
        } catch (RestClientException ex) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "DiOTP service tak connection nahi ho paya. Thodi der baad try karein.");
        }
    }

    public void verifyOtp(String requestId, String code) {
        requireConfigured();

        if (requestId == null || requestId.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "OTP request ID missing hai. Naya OTP maangein.");
        }
        if (code == null || !code.matches("\\d{4,10}")) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "OTP 4 se 10 digits ka hona chahiye");
        }

        try {
            JsonNode response = client.post()
                    .uri("/otp/verify")
                    .headers(h -> h.setBearerAuth(apiKey))
                    .body(Map.of(
                            "request_id", requestId,
                            "code", code
                    ))
                    .retrieve()
                    .body(JsonNode.class);

            if (response == null || !response.path("verified").asBoolean(false)) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "Galat ya expire OTP. Naya OTP maangein.");
            }

        } catch (RestClientResponseException ex) {
            throw mapError(ex, true);
        } catch (RestClientException ex) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "DiOTP service se verification nahi ho paya. Thodi der baad try karein.");
        }
    }

    private void requireConfigured() {
        if (apiKey.isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "DiOTP API key configure nahi hai. Render Environment mein DIOTP_API_KEY check karein.");
        }
    }

    private ApiException mapError(RestClientResponseException ex, boolean verifying) {
        int status = ex.getStatusCode().value();

        if (status == 401 || status == 403) {
            return new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "DiOTP API key invalid hai ya account permission nahi hai.");
        }
        if (status == 429) {
            return new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    verifying
                            ? "OTP verify attempts limit ho gayi. Naya OTP maangein."
                            : "OTP limit ya resend cooldown. Thodi der baad try karein.");
        }
        if (verifying && (status == 400 || status == 404 || status == 409 || status == 410)) {
            return new ApiException(HttpStatus.BAD_REQUEST,
                    "Galat, expire ya already used OTP. Naya OTP maangein.");
        }
        if (status == 422) {
            return new ApiException(HttpStatus.BAD_REQUEST,
                    "DiOTP request details invalid hain. API request configuration check karein.");
        }
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                verifying
                        ? "DiOTP se OTP verify nahi ho paya. Dobara try karein."
                        : "DiOTP se OTP send nahi ho paya. Account, test mode aur balance check karein.");
    }
}
