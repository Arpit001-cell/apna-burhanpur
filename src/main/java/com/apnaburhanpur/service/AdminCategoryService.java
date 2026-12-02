package com.apnaburhanpur.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.apnaburhanpur.dto.*;
import com.apnaburhanpur.entity.Category;
import com.apnaburhanpur.exception.ApiException;
import com.apnaburhanpur.exception.ResourceNotFoundException;
import com.apnaburhanpur.repository.CategoryRepository;
import com.apnaburhanpur.util.SlugUtil;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminCategoryService {

    private final CategoryRepository categoryRepository;

    @Transactional(readOnly = true)
    public List<AdminCategoryResponse> list() {
        return categoryRepository.findAll().stream()
                .sorted((a, b) -> a.getName().compareToIgnoreCase(b.getName()))
                .map(this::toDto).toList();
    }

    @Transactional
    public AdminCategoryResponse create(CategoryRequest req) {
        String name = clean(req.name());
        String slug = SlugUtil.toSlug(name);
        if (categoryRepository.existsBySlug(slug)) {
            throw new ApiException(HttpStatus.CONFLICT, "Ye category pehle se hai");
        }
        Category c = new Category();
        c.setName(name);
        c.setSlug(slug);
        c.setIcon(req.icon());
        c.setActive(req.active() == null || req.active());
        return toDto(categoryRepository.save(c));
    }

    @Transactional
    public AdminCategoryResponse update(Long id, CategoryRequest req) {
        Category c = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category nahi mili"));
        c.setName(clean(req.name()));
        if (req.icon() != null) c.setIcon(req.icon());
        if (req.active() != null) c.setActive(req.active());
        return toDto(categoryRepository.save(c));
    }

    private String clean(String name) {
        if (name == null || name.trim().length() < 2) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Category ka naam kam se kam 2 akshar ka ho");
        }
        return name.trim();
    }

    private AdminCategoryResponse toDto(Category c) {
        return new AdminCategoryResponse(c.getId(), c.getName(), c.getSlug(), c.getIcon(), c.isActive());
    }
}