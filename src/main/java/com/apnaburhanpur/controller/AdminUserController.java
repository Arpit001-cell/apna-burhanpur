package com.apnaburhanpur.controller;

import com.apnaburhanpur.dto.UserResponse;
import com.apnaburhanpur.entity.AppUser;
import com.apnaburhanpur.entity.Role;
import com.apnaburhanpur.exception.ApiException;
import com.apnaburhanpur.repository.AppUserRepository;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Admin ke liye: dusre admins jodna / hatana. Har admin apne phone par OTP lekar login karega. */
@RestController
@RequestMapping("/api/admin/admins")
@RequiredArgsConstructor
public class AdminUserController {

    private final AppUserRepository userRepository;

    @GetMapping
    public List<UserResponse> list() {
        return userRepository.findAll().stream()
                .filter(u -> u.getRoles().contains(Role.ADMIN))
                .map(u -> new UserResponse(u.getId(), u.getName(), u.getMobile(), u.getRole().name()))
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse add(@RequestBody Map<String, String> body) {
        String mobile = body.get("mobile") == null ? "" : body.get("mobile").trim();
        String name = body.get("name") == null ? null : body.get("name").trim();
        if (!mobile.matches("^[6-9]\\d{9}$")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Sahi 10 digit ka mobile number likhein");
        }
        if (name != null && name.length() > 80) {
            name = name.substring(0, 80);
        }
        AppUser u = userRepository.findByMobile(mobile).orElse(null);
        if (u == null) {
            u = AppUser.builder().mobile(mobile).name(name == null || name.isBlank() ? "Admin" : name)
                    .role(Role.ADMIN).roles(java.util.EnumSet.of(Role.ADMIN)).build();
        } else {
            u.getRoles().add(Role.ADMIN);
            u.setRole(Role.ADMIN);
            u.setActive(true);
            if (name != null && !name.isBlank()) {
                u.setName(name);
            }
        }
        u = userRepository.save(u);
        return new UserResponse(u.getId(), u.getName(), u.getMobile(), u.getRole().name());
    }

    @DeleteMapping("/{id}")
    public Map<String, String> remove(@AuthenticationPrincipal Long myId, @PathVariable Long id) {
        if (id.equals(myId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Aap khud ko admin se nahi hata sakte");
        }
        AppUser u = userRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User nahi mila"));
        if (!u.getRoles().contains(Role.ADMIN)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Ye admin nahi hai");
        }
        u.getRoles().remove(Role.ADMIN);
        if (u.getRoles().isEmpty()) {
            u.getRoles().add(Role.CLIENT);
            u.setRole(Role.CLIENT);
        } else if (u.getRole() == Role.ADMIN) {
            u.setRole(u.getRoles().iterator().next());
        }
        userRepository.save(u);
        return Map.of("message", "Admin hata diya gaya");
    }
}
