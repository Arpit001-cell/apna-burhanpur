package com.apnaburhanpur.dto;


import java.time.LocalDate;

public record BannerResponse(Long id, String title, String imageUrl, String linkUrl, String placement,
                             LocalDate startDate, LocalDate endDate, boolean active) {}