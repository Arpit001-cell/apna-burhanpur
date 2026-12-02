package com.apnaburhanpur.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.apnaburhanpur.dto.BannerRequest;
import com.apnaburhanpur.dto.BannerResponse;
import com.apnaburhanpur.service.BannerService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/banners")
@RequiredArgsConstructor
public class AdminBannerController {

    private final BannerService service;

    @GetMapping
    public List<BannerResponse> list() {
        return service.adminList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BannerResponse create(@RequestBody BannerRequest req) {
        return service.create(req);
    }

    @PutMapping("/{id}")
    public BannerResponse update(@PathVariable Long id, @RequestBody BannerRequest req) {
        return service.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}