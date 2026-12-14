package com.apnaburhanpur.service;

import com.apnaburhanpur.dto.AuthResponse;
import com.apnaburhanpur.dto.FirebaseLoginRequest;
import com.apnaburhanpur.dto.UserResponse;
import com.apnaburhanpur.dto.VerifyOtpRequest;
import com.apnaburhanpur.entity.AppUser;
import com.apnaburhanpur.entity.Role;
import com.apnaburhanpur.exception.ApiException;
import com.apnaburhanpur.repository.AppUserRepository;
import com.apnaburhanpur.security.JwtService;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AppUserRepository userRepository;
    private final JwtService jwtService;
    private final FirebaseTokenService firebase;
    private final DiOtpService diOtpService;

    /** role = kis login page se aaye: CLIENT / OWNER / ADMIN (khali = CLIENT). */
    public String sendOtp(String mobile, String role, String clientIp) {
        Role portal = portal(role);
        // SMS bhejne se PEHLE check, taaki galat login page par SMS kharch na ho
        if (mobile == null || !mobile.matches("^[6-9]\\d{9}$")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Sahi 10 digit ka mobile number likhein");
        }
        checkPortal(portal, userRepository.findByMobile(mobile));
        return diOtpService.sendOtp(mobile);
    }

    /** Sirf check: ye number is login page par chalega ya nahi (SMS bheje bina). */
    public void checkLogin(String mobile, String role) {
        if (mobile == null || !mobile.matches("^[6-9]\\d{9}$")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Sahi 10 digit ka mobile number likhein");
        }
        checkPortal(portal(role), userRepository.findByMobile(mobile));
    }

    /** Firebase se OTP verify hone ke baad: uska ID token dekar apna JWT lein. */
    public AuthResponse firebaseLogin(FirebaseLoginRequest req) {
        String mobile = firebase.verifyAndGetMobile(req.idToken());
        return finishLogin(mobile, portal(req.role()), req.name());
    }

    public AuthResponse verifyOtp(VerifyOtpRequest req) {
        Role portal = portal(req.role());
        // Pehle role check (ADMIN/OWNER/CLIENT alag login), phir OTP
        checkPortal(portal, userRepository.findByMobile(req.mobile()));
        diOtpService.verifyOtp(req.requestId(), req.otp());
        return finishLogin(req.mobile(), portal, req.name());
    }

    private AuthResponse finishLogin(String mobile, Role portal, String nameIn) {
        checkPortal(portal, userRepository.findByMobile(mobile));
        AppUser user = userRepository.findByMobile(mobile).orElseGet(() -> createUser(mobile, nameIn, portal));

        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Ye account band hai");
        }
        // Client baad mein owner ban sakta hai. ADMIN koi nahi ban sakta.
        if (user.getRole() == Role.CLIENT && portal == Role.OWNER) {
            user.setRole(Role.OWNER);
            userRepository.save(user);
        }
        return new AuthResponse(jwtService.generate(user), toResponse(user));
    }

    public UserResponse me(Long userId) {
        AppUser user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User nahi mila"));
        return toResponse(user);
    }

    private Role portal(String role) {
        if (role == null || role.isBlank()) {
            return Role.CLIENT;
        }
        try {
            return Role.valueOf(role.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Galat login type");
        }
    }

    private void checkPortal(Role portal, Optional<AppUser> found) {
        if (found.isEmpty()) {
            if (portal == Role.ADMIN) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Ye number admin ka nahi hai");
            }
            return; // naya customer/owner ban jayega
        }
        Role actual = found.get().getRole();
        if (portal == Role.ADMIN && actual != Role.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Ye number admin ka nahi hai");
        }
        if (actual == Role.ADMIN && portal != Role.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Ye admin number hai, Admin login page se login karein");
        }
        if (actual == Role.OWNER && portal == Role.CLIENT) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Ye number Owner ka hai, Owner login se login karein");
        }
    }

    private AppUser createUser(String mobile, String nameIn, Role portal) {
        String name = nameIn == null ? null : nameIn.trim();
        if (name != null && name.length() > 80) {
            name = name.substring(0, 80);
        }
        return userRepository.save(AppUser.builder()
                .mobile(mobile)
                .name(name)
                .role(portal == Role.OWNER ? Role.OWNER : Role.CLIENT)
                .build());
    }

    private UserResponse toResponse(AppUser u) {
        return new UserResponse(u.getId(), u.getName(), u.getMobile(), u.getRole().name());
    }
}
