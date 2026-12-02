package com.apnaburhanpur.dto;


import java.util.List;

public record ReviewSummaryResponse(double average, long count, List<ReviewResponse> reviews) {}