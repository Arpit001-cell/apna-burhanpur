package com.apnaburhanpur.controller;

import java.util.List;

import org.springframework.web.bind.annotation.*;

import com.apnaburhanpur.dto.*;
import com.apnaburhanpur.service.AdminBusinessService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/businesses")
@RequiredArgsConstructor
public class AdminBusinessController {

    private final AdminBusinessService service;

    @GetMapping
    public List<AdminBusinessResponse> list(@RequestParam(required = false) String status) {
        return service.list(status);
    }

    @GetMapping("/{id}")
    public AdminBusinessResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PutMapping("/{id}/approve")
    public AdminBusinessResponse approve(@PathVariable Long id) {
        return service.approve(id);
    }

    @PutMapping("/{id}/reject")
    public AdminBusinessResponse reject(@PathVariable Long id, @RequestBody RejectRequest req) {
        return service.reject(id, req);
    }

    @PutMapping("/{id}/featured")
    public AdminBusinessResponse featured(@PathVariable Long id, @RequestBody FeaturedRequest req) {
        return service.setFeatured(id, req);
    }

    @PutMapping("/{id}/verified")
    public AdminBusinessResponse verified(@PathVariable Long id, @RequestBody VerifiedRequest req) {
        return service.setVerified(id, req);
    }
}