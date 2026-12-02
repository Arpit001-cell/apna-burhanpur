package com.apnaburhanpur.dto;

// role: CLIENT (customer) / OWNER / ADMIN - kis login page se aaye. Khali ho to CLIENT maana jayega.
public record SendOtpRequest(String mobile, String role) {}
