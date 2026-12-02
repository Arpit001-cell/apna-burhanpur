package com.apnaburhanpur.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.apnaburhanpur.dto.ContactResponse;
import com.apnaburhanpur.service.ContactService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/messages")
@RequiredArgsConstructor
public class AdminMessageController {

    private final ContactService service;

    @GetMapping
    public List<ContactResponse> list() {
        return service.adminList();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}