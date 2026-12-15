package com.apnaburhanpur.config;

import com.apnaburhanpur.entity.Area;
import com.apnaburhanpur.entity.AppUser;
import com.apnaburhanpur.entity.Category;
import com.apnaburhanpur.entity.City;
import com.apnaburhanpur.entity.Role;
import com.apnaburhanpur.repository.AppUserRepository;
import com.apnaburhanpur.repository.AreaRepository;
import com.apnaburhanpur.repository.CategoryRepository;
import com.apnaburhanpur.repository.CityRepository;
import java.util.List;
import java.util.EnumSet;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final CityRepository cityRepository;
    private final AreaRepository areaRepository;
    private final CategoryRepository categoryRepository;
    private final AppUserRepository userRepository;

    @Value("${app.admin.mobile:9999999999}")
    private String adminMobile;

    // Explicit allow-list for a test account that may use all three portals.
    @Value("${app.test.multi-role-mobile:}")
    private String multiRoleMobile;

    @Override
    @Transactional
    public void run(String... args) {
        if (cityRepository.count() == 0) {
            City burhanpur = cityRepository.save(City.builder()
                    .name("Burhanpur").slug("burhanpur").state("Madhya Pradesh").build());
            List<String> areas = List.of("Shanwara", "Itwara Bazar", "Lalbagh", "Badshahi Qila Road",
                    "Station Road", "Gandhi Chowk", "Bohrwada", "Nepanagar Road");
            areaRepository.saveAll(areas.stream()
                    .map(n -> Area.builder().city(burhanpur).name(n).build()).toList());
        }

        if (categoryRepository.count() == 0) {
            String[][] cats = {
                    {"Restaurants & Food", "restaurants", "🍴"},
                    {"Shopping", "shopping", "🛍️"},
                    {"Healthcare", "healthcare", "➕"},
                    {"Beauty & Salon", "beauty", "💄"},
                    {"Real Estate", "real-estate", "🏠"},
                    {"Automobile", "automobile", "🚗"},
                    {"Education", "education", "🎓"},
                    {"Home Services", "home-services", "🛠️"},
                    {"Professional Services", "professional", "💼"},
                    {"Finance & Insurance", "finance", "🏦"},
                    {"Digital & IT", "digital-it", "💻"}
            };
            for (String[] c : cats) {
                categoryRepository.save(Category.builder().name(c[0]).slug(c[1]).icon(c[2]).build());
            }
        }

        // Migrate all existing single-role accounts into the new roles collection.
        for (AppUser user : userRepository.findAll()) {
            if (user.getRoles().isEmpty() && user.getRole() != null) {
                user.getRoles().add(user.getRole());
                userRepository.save(user);
            }
        }

        // Seed configured administrator accounts. The test multi-role allow-list is separate.
        // OTP is still sent and verified by the normal DiOtpService flow.
        for (String m : adminMobile.split(",")) {
            String mobile = m.trim();
            if (mobile.isEmpty()) continue;

            AppUser user = userRepository.findByMobile(mobile).orElseGet(() ->
                    AppUser.builder().name("Admin").mobile(mobile).role(Role.ADMIN)
                            .roles(EnumSet.of(Role.ADMIN)).build());
            user.getRoles().add(Role.ADMIN);
            user.setRole(Role.ADMIN);
            user.setActive(true);
            userRepository.save(user);
        }

        // Only numbers explicitly listed in TEST_MULTI_ROLE_MOBILE get all portals.
        for (String m : multiRoleMobile.split(",")) {
            String mobile = m.trim();
            if (mobile.isEmpty()) continue;
            AppUser user = userRepository.findByMobile(mobile).orElseGet(() ->
                    AppUser.builder().name("Test User").mobile(mobile).role(Role.CLIENT)
                            .roles(EnumSet.of(Role.CLIENT)).build());
            // CLIENT + OWNER are test grants; ADMIN must independently be in app.admin.mobile.
            user.getRoles().add(Role.CLIENT);
            user.getRoles().add(Role.OWNER);
            user.setActive(true);
            userRepository.save(user);
        }
    }
}