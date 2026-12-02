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

        // app.admin.mobile mein ek ya kai numbers (comma se alag) likh sakte hain: har number ek admin
        for (String m : adminMobile.split(",")) {
            String mobile = m.trim();
            if (mobile.isEmpty()) {
                continue;
            }
            AppUser existing = userRepository.findByMobile(mobile).orElse(null);
            if (existing == null) {
                userRepository.save(AppUser.builder().name("Admin").mobile(mobile).role(Role.ADMIN).build());
            } else if (existing.getRole() != Role.ADMIN) {
                existing.setRole(Role.ADMIN);
                userRepository.save(existing);
            }
        }
    }
}