package com.apnaburhanpur.service;

import com.apnaburhanpur.client.NotificationClient;
import com.apnaburhanpur.entity.OtpToken;
import com.apnaburhanpur.exception.ApiException;
import com.apnaburhanpur.repository.OtpTokenRepository;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class OtpService {

    private static final Pattern MOBILE = Pattern.compile("^[6-9]\\d{9}$");
    private static final int MAX_ATTEMPTS = 5;

    private final OtpTokenRepository otpTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificationClient notificationClient;
    private final SecureRandom random = new SecureRandom();

    @Value("${app.otp.expiry-minutes:5}")
    private int expiryMinutes;

    @Value("${app.otp.dev-mode:true}")
    private boolean devMode;

    /**
     * Creates an OTP and sends it.
     * - dev-mode=true: OTP is printed in the console; if notification-service is down, login still works.
     * - dev-mode=false: the SMS must go out through notification-service, otherwise a clear error is shown.
     */
    public void send(String mobile, String clientIp) {
        checkMobile(mobile);
        otpTokenRepository.findTopByMobileOrderByCreatedAtDesc(mobile).ifPresent(last -> {
            if (last.getCreatedAt().isAfter(LocalDateTime.now().minusSeconds(30))) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "30 second baad dobara OTP maangein");
            }
        });

        String otp = String.format("%06d", random.nextInt(1_000_000));
        OtpToken saved = otpTokenRepository.save(OtpToken.builder()
                .mobile(mobile)
                .otpHash(passwordEncoder.encode(otp))
                .expiresAt(LocalDateTime.now().plusMinutes(expiryMinutes))
                .build());

        if (devMode) {
            log.info("DEV OTP for {} = {}", mobile, otp);
        }

        if (notificationClient.isEnabled()) {
            try {
                notificationClient.sendOtp(mobile, otp, clientIp);
            } catch (ApiException e) {
                if (devMode) {
                    log.warn("notification-service failed ({}). Dev mode: OTP upar console mein hai.", e.getMessage());
                    return;
                }
                otpTokenRepository.delete(saved); // SMS nahi gaya to 30 sec ka wait na lage
                throw e;
            }
        } else if (!devMode) {
            otpTokenRepository.delete(saved);
            log.error("OTP not delivered: dev-mode=false and app.notification.enabled=false");
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "SMS service set nahi hai. Admin se sampark karein.");
        }
    }

    // noRollbackFor: galat OTP par bhi 'attempts' ka count save hona chahiye
    @Transactional(noRollbackFor = ApiException.class)
    public void verify(String mobile, String otp) {
        checkMobile(mobile);
        if (otp == null || !otp.matches("\\d{6}")) {
            throw bad("6 digit ka OTP likhein");
        }
        OtpToken token = otpTokenRepository.findTopByMobileAndUsedFalseOrderByCreatedAtDesc(mobile)
                .orElseThrow(() -> bad("Pehle OTP maangein"));
        if (token.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw bad("OTP expire ho gaya, naya OTP maangein");
        }
        if (token.getAttempts() >= MAX_ATTEMPTS) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Bahut galat koshish, naya OTP maangein");
        }
        token.setAttempts(token.getAttempts() + 1);
        if (!passwordEncoder.matches(otp, token.getOtpHash())) {
            otpTokenRepository.save(token);
            throw bad("Galat OTP");
        }
        token.setUsed(true);
        otpTokenRepository.save(token);
    }

    private void checkMobile(String mobile) {
        if (mobile == null || !MOBILE.matcher(mobile).matches()) {
            throw bad("Sahi 10 digit ka mobile number likhein");
        }
    }

    private ApiException bad(String msg) {
        return new ApiException(HttpStatus.BAD_REQUEST, msg);
    }
}
