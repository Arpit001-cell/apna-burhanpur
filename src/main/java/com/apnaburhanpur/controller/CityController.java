package com.apnaburhanpur.controller;

import com.apnaburhanpur.dto.AreaResponse;
import com.apnaburhanpur.dto.CityResponse;
import com.apnaburhanpur.service.CityService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cities")
@RequiredArgsConstructor
public class CityController {

    private final CityService cityService;

    @GetMapping
    public List<CityResponse> cities() {
        return cityService.getActiveCities();
    }

    @GetMapping("/{slug}/areas")
    public List<AreaResponse> areas(@PathVariable String slug) {
        return cityService.getAreas(slug);
    }
}