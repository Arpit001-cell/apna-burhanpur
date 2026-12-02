package com.apnaburhanpur.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.apnaburhanpur.dto.BusinessResponse;
import com.apnaburhanpur.dto.HomeResponse;
import com.apnaburhanpur.repository.BusinessRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class HomeService {

    private final BusinessRepository businessRepository;
    private final BusinessService businessService;
    private final BannerService bannerService;

    @Transactional(readOnly = true)
    public HomeResponse home(String citySlug) {
        LocalDate today = LocalDate.now();

        List<BusinessResponse> featured = businessRepository
                .findFeaturedLive(citySlug, today, PageRequest.of(0, 8))
                .stream().map(businessService::toResponse).toList();

        List<BusinessResponse> latest = businessRepository
                .searchLive(citySlug, "", "", 0L, "", today, PageRequest.of(0, 8))
                .getContent().stream().map(businessService::toResponse).toList();

        return new HomeResponse(featured, latest, bannerService.live(null));
    }
}