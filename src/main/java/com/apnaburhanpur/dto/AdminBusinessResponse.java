package com.apnaburhanpur.dto;

public record AdminBusinessResponse(BusinessResponse business, Long ownerId, String ownerName, String ownerMobile) {}