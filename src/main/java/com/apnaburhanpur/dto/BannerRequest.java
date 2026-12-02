package com.apnaburhanpur.dto;

import java.time.LocalDate;

public record BannerRequest(String title, String imageUrl, String linkUrl, String placement,
                            LocalDate startDate, LocalDate endDate, Boolean active) {}