package com.apnaburhanpur.controller;

import com.apnaburhanpur.dto.AuthResponse;
import com.apnaburhanpur.dto.FirebaseLoginRequest;
import com.apnaburhanpur.dto.SendOtpRequest;
import com.apnaburhanpur.dto.UserResponse;
import com.apnaburhanpur.dto.VerifyOtpRequest;
import com.apnaburhanpur.service.AuthService;
import com.apnaburhanpur.service.FirebaseTokenService;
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
    private final FirebaseTokenService firebase;

    @PostMapping("/send-otp")
    public Map<String, String> sendOtp(@RequestBody SendOtpRequest req, HttpServletRequest request) {
        // client IP goes to notification-service for per-IP rate limiting
        authService.sendOtp(req.mobile(), req.role(), request.getRemoteAddr());
        return Map.of("message", "OTP bhej diya gaya");
    }

    /** Frontend poochta hai: login Firebase se hoga ya purane OTP se. */
    @GetMapping("/config")
    public Map<String, Object> config() {
        if (firebase.isEnabled()) {
            return Map.of("mode", "firebase", "firebase", firebase.webConfig());
        }
        return Map.of("mode", "otp");
    }

    /** SMS bhejne se pehle: kya ye number is login page (Customer/Owner/Admin) par chalega? */
    @PostMapping("/check-login")
    public Map<String, String> checkLogin(@RequestBody SendOtpRequest req) {
        authService.checkLogin(req.mobile(), req.role());
        return Map.of("message", "ok");
    }

    @PostMapping("/firebase-login")
    public AuthResponse firebaseLogin(@RequestBody FirebaseLoginRequest req) {
        return authService.firebaseLogin(req);
    }

    @PostMapping("/verify-otp")
    public AuthResponse verifyOtp(@RequestBody VerifyOtpRequest req) {
        return authService.verifyOtp(req);
    }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal Long userId) {
        return authService.me(userId);
    }
}