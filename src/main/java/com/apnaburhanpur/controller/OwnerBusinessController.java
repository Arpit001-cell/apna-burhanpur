package com.apnaburhanpur.controller;

import com.apnaburhanpur.dto.BusinessRequest;
import com.apnaburhanpur.dto.BusinessResponse;
import com.apnaburhanpur.service.BusinessService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/owner/businesses")
@RequiredArgsConstructor
public class OwnerBusinessController {

    private final BusinessService businessService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BusinessResponse create(@AuthenticationPrincipal Long userId, @RequestBody BusinessRequest req) {
        return businessService.create(userId, req);
    }

    @GetMapping
    public List<BusinessResponse> mine(@AuthenticationPrincipal Long userId) {
        return businessService.listMine(userId);
    }

    @GetMapping("/{id}")
    public BusinessResponse one(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return businessService.getMine(userId, id);
    }

    @PutMapping("/{id}")
    public BusinessResponse update(@AuthenticationPrincipal Long userId, @PathVariable Long id,
                                   @RequestBody BusinessRequest req) {
        return businessService.update(userId, id, req);
    }

    @PostMapping(value = "/{id}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BusinessResponse addPhoto(@AuthenticationPrincipal Long userId, @PathVariable Long id,
                                     @RequestParam("file") MultipartFile file) {
        return businessService.addPhoto(userId, id, file);
    }

    @DeleteMapping("/{id}/photos/{photoId}")
    public BusinessResponse deletePhoto(@AuthenticationPrincipal Long userId, @PathVariable Long id,
                                        @PathVariable Long photoId) {
        return businessService.deletePhoto(userId, id, photoId);
    }
}