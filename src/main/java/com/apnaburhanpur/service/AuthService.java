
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

    public String sendOtp(String mobile, String role, String clientIp) {

        validateMobile(mobile);

        Role portal = portal(role);

        Optional<AppUser> user = userRepository.findByMobile(mobile);

        checkPortal(portal, user);

        return diOtpService.sendOtp(mobile);
    }

    public void checkLogin(String mobile, String role) {

        validateMobile(mobile);

        checkPortal(portal(role), userRepository.findByMobile(mobile));
    }

    public AuthResponse firebaseLogin(FirebaseLoginRequest req) {

        String mobile = firebase.verifyAndGetMobile(req.idToken());

        validateMobile(mobile);

        Role portal = portal(req.role());

        checkPortal(portal, userRepository.findByMobile(mobile));

        return finishLogin(mobile, portal, req.name());
    }

    public AuthResponse verifyOtp(VerifyOtpRequest req) {

        validateMobile(req.mobile());

        Role portal = portal(req.role());

        checkPortal(portal, userRepository.findByMobile(req.mobile()));

        diOtpService.verifyOtp(req.requestId(), req.otp());

        return finishLogin(req.mobile(), portal, req.name());
    }

    private AuthResponse finishLogin(String mobile, Role portal, String nameIn) {

        Optional<AppUser> existing = userRepository.findByMobile(mobile);

        checkPortal(portal, existing);

        AppUser user = existing.orElseGet(
                () -> createUser(mobile, nameIn, portal)
        );

        if (!user.isActive()) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "Ye account band hai"
            );
        }

        if (user.getRole() == Role.CLIENT && portal == Role.OWNER) {
            user.setRole(Role.OWNER);
            userRepository.save(user);
        }

        return new AuthResponse(
                jwtService.generate(user),
                toResponse(user)
        );
    }

    public UserResponse me(Long userId) {

        AppUser user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.UNAUTHORIZED,
                        "User nahi mila"
                ));

        return toResponse(user);
    }

    private void validateMobile(String mobile) {

        if (mobile == null || !mobile.matches("^[6-9]\\d{9}$")) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Sahi 10 digit ka mobile number likhein"
            );
        }
    }

    private Role portal(String role) {

        if (role == null || role.isBlank()) {
            return Role.CLIENT;
        }

        try {
            return Role.valueOf(role.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "Galat login type"
            );
        }
    }

    private void checkPortal(Role portal, Optional<AppUser> found) {

        if (found.isEmpty()) {

            if (portal == Role.ADMIN) {
                throw new ApiException(
                        HttpStatus.FORBIDDEN,
                        "Ye number admin ka nahi hai"
                );
            }

            return;
        }

        Role actual = found.get().getRole();

        // Admin portal par sirf Admin account allowed hai
        if (portal == Role.ADMIN && actual != Role.ADMIN) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "Ye number admin ka nahi hai"
            );
        }

        // Admin account ko Customer portal se block nahi karna
        // Admin ka original role ADMIN hi rahega

        // Owner account Customer portal se login nahi kar sakta
        if (actual == Role.OWNER && portal == Role.CLIENT) {
            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "Ye number Owner ka hai, Owner login se login karein"
            );
        }
    }

    private AppUser createUser(String mobile, String nameIn, Role portal) {

        String name = nameIn == null ? null : nameIn.trim();

        if (name != null && name.length() > 80) {
            name = name.substring(0, 80);
        }

        return userRepository.save(
                AppUser.builder()
                        .mobile(mobile)
                        .name(name)
                        .role(portal == Role.OWNER ? Role.OWNER : Role.CLIENT)
                        .build()
        );
    }

    private UserResponse toResponse(AppUser user) {

        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getMobile(),
                user.getRole().name()
        );
    }
}
