package com.apnaburhanpur.service;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.apnaburhanpur.dto.BannerRequest;
import com.apnaburhanpur.dto.BannerResponse;
import com.apnaburhanpur.entity.Banner;
import com.apnaburhanpur.entity.BannerPlacement;
import com.apnaburhanpur.exception.ApiException;
import com.apnaburhanpur.exception.ResourceNotFoundException;
import com.apnaburhanpur.repository.BannerRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class BannerService {

    private final BannerRepository bannerRepository;

    @Transactional(readOnly = true)
    public List<BannerResponse> adminList() {
        return bannerRepository.findAllByOrderByIdDesc().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<BannerResponse> live(String placement) {
        LocalDate today = LocalDate.now();
        List<Banner> list = (placement == null || placement.isBlank())
                ? bannerRepository.findLive(today)
                : bannerRepository.findLiveByPlacement(parsePlacement(placement), today);
        return list.stream().map(this::toDto).toList();
    }

    @Transactional
    public BannerResponse create(BannerRequest req) {
        Banner b = new Banner();
        apply(b, req);
        b.setActive(req.active() == null || req.active());
        return toDto(bannerRepository.save(b));
    }

    @Transactional
    public BannerResponse update(Long id, BannerRequest req) {
        Banner b = bannerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Banner nahi mila"));
        apply(b, req);
        if (req.active() != null) b.setActive(req.active());
        return toDto(bannerRepository.save(b));
    }

    @Transactional
    public void delete(Long id) {
        if (!bannerRepository.existsById(id)) {
            throw new ResourceNotFoundException("Banner nahi mila");
        }
        bannerRepository.deleteById(id);
    }

    private void apply(Banner b, BannerRequest req) {
        String title = req.title() == null ? "" : req.title().trim();
        if (title.length() < 2 || title.length() > 120) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Title 2 se 120 akshar ka ho");
        }
        String image = req.imageUrl() == null ? "" : req.imageUrl().trim();
        if (image.isEmpty() || image.length() > 255) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "imageUrl zaroori hai (max 255 akshar)");
        }
        String link = req.linkUrl() == null ? null : req.linkUrl().trim();
        if (link != null && link.length() > 255) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "linkUrl 255 akshar se chhota rakho");
        }
        if (req.startDate() != null && req.endDate() != null && req.endDate().isBefore(req.startDate())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "endDate startDate se pehle nahi ho sakti");
        }
        b.setTitle(title);
        b.setImageUrl(image);
        b.setLinkUrl(link == null || link.isEmpty() ? null : link);
        b.setPlacement(parsePlacement(req.placement()));
        b.setStartDate(req.startDate());
        b.setEndDate(req.endDate());
    }

    private BannerPlacement parsePlacement(String value) {
        try {
            return BannerPlacement.valueOf(value == null ? "" : value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "placement galat hai. Ye values chalengi: " + Arrays.toString(BannerPlacement.values()));
        }
    }

    private BannerResponse toDto(Banner b) {
        return new BannerResponse(b.getId(), b.getTitle(), b.getImageUrl(), b.getLinkUrl(),
                b.getPlacement().name(), b.getStartDate(), b.getEndDate(), b.isActive());
    }
}