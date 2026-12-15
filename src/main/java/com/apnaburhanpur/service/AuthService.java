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
import java.util.EnumSet;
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
        // Owner registration may add OWNER to an existing CLIENT account.
        // ADMIN is only granted by the configured admin seeder/admin management.
        if (portal == Role.OWNER && !user.getRoles().contains(Role.OWNER)
                && user.getRoles().contains(Role.CLIENT)) {
            user.getRoles().add(Role.OWNER);
        }
        if (!user.getRoles().contains(portal)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Is login role ki permission nahi hai");
        }
        user.setRole(portal); // keep legacy column in sync
        userRepository.save(user);
        return new AuthResponse(jwtService.generate(user, portal), toResponse(user, portal));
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
        AppUser user = found.get();
        // Migrate older records lazily from the existing single-role column.
        if (user.getRoles().isEmpty() && user.getRole() != null) {
            user.getRoles().add(user.getRole());
            userRepository.save(user);
        }
        if (portal == Role.ADMIN && !user.getRoles().contains(Role.ADMIN)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Ye number admin ka nahi hai");
        }
        if (portal == Role.OWNER && !user.getRoles().contains(Role.OWNER)
                && !user.getRoles().contains(Role.CLIENT)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Pehle customer account banayein");
        }
        if (portal == Role.CLIENT && !user.getRoles().contains(Role.CLIENT)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Ye number Customer login ke liye allowed nahi hai");
        }
    }

    private AppUser createUser(String mobile, String nameIn, Role portal) {
        String name = nameIn == null ? null : nameIn.trim();
        if (name != null && name.length() > 80) {
            name = name.substring(0, 80);
        }
        Role initialRole = portal == Role.OWNER ? Role.OWNER : Role.CLIENT;
        return userRepository.save(AppUser.builder()
                .mobile(mobile)
                .name(name)
                .role(initialRole)
                .roles(EnumSet.of(initialRole))
                .build());
    }

    private UserResponse toResponse(AppUser u) {
        return toResponse(u, u.getRole());
    }

    private UserResponse toResponse(AppUser u, Role activeRole) {
        return new UserResponse(u.getId(), u.getName(), u.getMobile(), activeRole.name());
    }
}
