package com.apnaburhanpur.dto;

public record VerifyOtpRequest(
        String mobile,
        String otp,
        String name,
        String role,
        String requestId
) {}
