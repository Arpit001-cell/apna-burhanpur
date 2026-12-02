package com.apnaburhanpur.dto;

import java.time.LocalDate;
public record FeaturedRequest(boolean featured, LocalDate until) {}