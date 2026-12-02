package com.apnaburhanpur.repository;

import com.apnaburhanpur.entity.OtpToken;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OtpTokenRepository extends JpaRepository<OtpToken, Long> {
    Optional<OtpToken> findTopByMobileOrderByCreatedAtDesc(String mobile);
    Optional<OtpToken> findTopByMobileAndUsedFalseOrderByCreatedAtDesc(String mobile);
}