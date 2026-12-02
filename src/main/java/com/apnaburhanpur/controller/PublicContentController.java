package com.apnaburhanpur.controller;


import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.apnaburhanpur.dto.BannerResponse;
import com.apnaburhanpur.dto.ContactRequest;
import com.apnaburhanpur.dto.ContactResponse;
import com.apnaburhanpur.service.BannerService;
import com.apnaburhanpur.service.ContactService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicContentController {

    private final ContactService contactService;
    private final BannerService bannerService;

    @PostMapping("/contact")
    @ResponseStatus(HttpStatus.CREATED)
    public ContactResponse contact(@RequestBody ContactRequest req) {
        return contactService.create(req);
    }

    @GetMapping("/banners")
    public List<BannerResponse> banners(@RequestParam(required = false) String placement) {
        return bannerService.live(placement);
    }
}