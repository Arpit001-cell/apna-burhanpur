package com.apnaburhanpur.dto;

import java.time.LocalDateTime;

public record ContactResponse(Long id, String name, String email, String message, LocalDateTime createdAt) {}