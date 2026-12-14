
package com.apnaburhanpur.controller;

import com.apnaburhanpur.dto.AuthResponse;
import com.apnaburhanpur.dto.FirebaseLoginRequest;
import com.apnaburhanpur.dto.SendOtpRequest;
import com.apnaburhanpur.dto.UserResponse;
import com.apnaburhanpur.dto.VerifyOtpRequest;
import com.apnaburhanpur.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    // OTP bhejna
    @PostMapping("/send-otp")
    public Map<String, String> sendOtp(
            @RequestBody SendOtpRequest req,
            HttpServletRequest request) {

        String requestId = authService.sendOtp(
                req.mobile(),
                req.role(),
                request.getRemoteAddr()
        );

        return Map.of(
                "message", "OTP bhej diya gaya",
                "requestId", requestId
        );
    }

    // Frontend ko batana ki DiOTP use ho raha hai
    @GetMapping("/config")
    public Map<String, Object> config() {
        return Map.of("mode", "diotp");
    }

    // OTP bhejne se pehle login role check
    @PostMapping("/check-login")
    public Map<String, String> checkLogin(
            @RequestBody SendOtpRequest req) {

        authService.checkLogin(req.mobile(), req.role());

        return Map.of("message", "ok");
    }

    // Firebase login (agar future mein enable karna ho)
    @PostMapping("/firebase-login")
    public AuthResponse firebaseLogin(
            @RequestBody FirebaseLoginRequest req) {

        return authService.firebaseLogin(req);
    }

    // DiOTP verification
    @PostMapping("/verify-otp")
    public AuthResponse verifyOtp(
            @RequestBody VerifyOtpRequest req) {

        return authService.verifyOtp(req);
    }

    // Logged-in user details
    @GetMapping("/me")
    public UserResponse me(
            @AuthenticationPrincipal Long userId) {

        return authService.me(userId);
    }
}
