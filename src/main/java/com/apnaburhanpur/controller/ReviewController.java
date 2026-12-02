package com.apnaburhanpur.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.apnaburhanpur.dto.ReviewRequest;
import com.apnaburhanpur.dto.ReviewResponse;
import com.apnaburhanpur.dto.ReviewSummaryResponse;
import com.apnaburhanpur.service.ReviewService;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService service;

    @GetMapping("/api/public/{citySlug}/businesses/{slug}/reviews")
    public ReviewSummaryResponse list(@PathVariable String citySlug, @PathVariable String slug) {
        return service.list(citySlug, slug);
    }

    @PostMapping("/api/user/{citySlug}/businesses/{slug}/reviews")
    public ReviewResponse add(@AuthenticationPrincipal Long userId,
                              @PathVariable String citySlug,
                              @PathVariable String slug,
                              @RequestBody ReviewRequest req) {
        return service.addOrUpdate(userId, citySlug, slug, req);
    }
}