package com.apnaburhanpur.controller;

import org.springframework.web.bind.annotation.*;

import com.apnaburhanpur.dto.BusinessResponse;
import com.apnaburhanpur.dto.PageResponse;
import com.apnaburhanpur.service.PublicBusinessService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/public/{citySlug}/businesses")
@RequiredArgsConstructor
public class PublicBusinessController {

    private final PublicBusinessService service;

    @GetMapping
    public PageResponse<BusinessResponse> search(
            @PathVariable String citySlug,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Long areaId,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return service.search(citySlug, category, areaId, q, page, size);
    }

    @GetMapping("/{slug}")
    public BusinessResponse detail(@PathVariable String citySlug, @PathVariable String slug) {
        return service.detail(citySlug, slug);
    }
}