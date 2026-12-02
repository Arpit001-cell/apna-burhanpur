package com.apnaburhanpur.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.apnaburhanpur.dto.ReviewRequest;
import com.apnaburhanpur.dto.ReviewResponse;
import com.apnaburhanpur.dto.ReviewSummaryResponse;
import com.apnaburhanpur.entity.Business;
import com.apnaburhanpur.entity.BusinessStatus;
import com.apnaburhanpur.entity.Review;
import com.apnaburhanpur.exception.ApiException;
import com.apnaburhanpur.exception.ResourceNotFoundException;
import com.apnaburhanpur.repository.AppUserRepository;
import com.apnaburhanpur.repository.BusinessRepository;
import com.apnaburhanpur.repository.ReviewRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final BusinessRepository businessRepository;
    private final AppUserRepository appUserRepository;

    /** Ek user ek shop par ek hi review de sakta hai. Dobara bhejne par purana review update ho jata hai. */
    @Transactional
    public ReviewResponse addOrUpdate(Long userId, String citySlug, String slug, ReviewRequest req) {
        if (req == null || req.rating() < 1 || req.rating() > 5) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Rating 1 se 5 ke beech honi chahiye");
        }
        String comment = req.comment() == null ? null : req.comment().trim();
        if (comment != null && comment.length() > 500) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Comment 500 akshar se chhota rakho");
        }
        if (comment != null && comment.isEmpty()) comment = null;

        Business b = findLive(citySlug, slug);
        if (b.getOwner().getId().equals(userId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Apni khud ki shop ka review nahi de sakte");
        }

        Review r = reviewRepository.findByBusinessIdAndUserId(b.getId(), userId)
                .orElseGet(() -> Review.builder()
                        .business(b)
                        .user(appUserRepository.getReferenceById(userId))
                        .build());
        r.setRating(req.rating());
        r.setComment(comment);
        return toDto(reviewRepository.save(r));
    }

    @Transactional(readOnly = true)
    public ReviewSummaryResponse list(String citySlug, String slug) {
        Business b = findLive(citySlug, slug);
        List<Review> list = reviewRepository.findByBusinessIdOrderByCreatedAtDesc(b.getId());
        double avg = list.stream().mapToInt(Review::getRating).average().orElse(0);
        avg = Math.round(avg * 10) / 10.0;
        return new ReviewSummaryResponse(avg, list.size(), list.stream().map(this::toDto).toList());
    }

    private Business findLive(String citySlug, String slug) {
        return businessRepository.findByCity_SlugAndSlugAndStatus(citySlug, slug, BusinessStatus.LIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Business nahi mili"));
    }

    private ReviewResponse toDto(Review r) {
        String name = r.getUser().getName();
        if (name == null || name.isBlank()) name = "Customer";
        return new ReviewResponse(r.getId(), name, r.getRating(), r.getComment(), r.getCreatedAt());
    }
}