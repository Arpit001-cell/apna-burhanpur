package com.apnaburhanpur.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.apnaburhanpur.dto.*;
import com.apnaburhanpur.service.AdminCategoryService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/categories")
@RequiredArgsConstructor
public class AdminCategoryController {

    private final AdminCategoryService service;

    @GetMapping
    public List<AdminCategoryResponse> list() {
        return service.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminCategoryResponse create(@RequestBody CategoryRequest req) {
        return service.create(req);
    }

    @PutMapping("/{id}")
    public AdminCategoryResponse update(@PathVariable Long id, @RequestBody CategoryRequest req) {
        return service.update(id, req);
    }
}