package com.apnaburhanpur.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.apnaburhanpur.entity.Review;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByBusinessIdOrderByCreatedAtDesc(Long businessId);
    Optional<Review> findByBusinessIdAndUserId(Long businessId, Long userId);
}