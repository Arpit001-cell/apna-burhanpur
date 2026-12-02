package com.apnaburhanpur.dto;

import java.time.LocalDateTime;
import java.util.List;

public record BusinessResponse(Long id, String name, String slug, String description, String phone,
                               String whatsapp, String address, String timing,
                               String city, Long areaId, String area,
                               Long categoryId, String category, String customCategory,
                               String status, String rejectReason, boolean featured, boolean verified,
                               List<PhotoResponse> photos, LocalDateTime createdAt) {}