package com.apnaburhanpur.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.apnaburhanpur.dto.*;
import com.apnaburhanpur.entity.*;
import com.apnaburhanpur.exception.ApiException;
import com.apnaburhanpur.exception.ResourceNotFoundException;
import com.apnaburhanpur.repository.BusinessRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminBusinessService {

    private final BusinessRepository businessRepository;
    private final BusinessService businessService;

    @Transactional(readOnly = true)
    public List<AdminBusinessResponse> list(String status) {
        List<Business> list;
        if (status == null || status.isBlank()) {
            list = businessRepository.findByStatusOrderByCreatedAtAsc(BusinessStatus.PENDING);
        } else if (status.equalsIgnoreCase("ALL")) {
            list = businessRepository.findAllByOrderByCreatedAtDesc();
        } else {
            BusinessStatus s;
            try {
                s = BusinessStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "status PENDING, LIVE, REJECTED ya ALL hona chahiye");
            }
            list = businessRepository.findByStatusOrderByCreatedAtAsc(s);
        }
        return list.stream().map(this::toAdmin).toList();
    }

    @Transactional(readOnly = true)
    public AdminBusinessResponse get(Long id) {
        return toAdmin(find(id));
    }

    @Transactional
    public AdminBusinessResponse approve(Long id) {
        Business b = find(id);
        b.setStatus(BusinessStatus.LIVE);
        b.setRejectReason(null);
        return toAdmin(businessRepository.save(b));
    }

    @Transactional
    public AdminBusinessResponse reject(Long id, RejectRequest req) {
        String reason = req == null || req.reason() == null ? "" : req.reason().trim();
        if (reason.length() < 5) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Reject karne ka karan kam se kam 5 akshar ka likho");
        }
        if (reason.length() > 255) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Karan 255 akshar se chhota rakho");
        }
        Business b = find(id);
        b.setStatus(BusinessStatus.REJECTED);
        b.setRejectReason(reason);
        b.setFeatured(false);
        return toAdmin(businessRepository.save(b));
    }

    @Transactional
    public AdminBusinessResponse setFeatured(Long id, FeaturedRequest req) {
        Business b = find(id);
        if (req.featured()) {
            if (b.getStatus() != BusinessStatus.LIVE) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Sirf LIVE business ko featured kar sakte ho");
            }
            LocalDate until = req.until() != null ? req.until() : LocalDate.now().plusDays(30);
            if (until.isBefore(LocalDate.now())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "until tareekh aaj ya baad ki honi chahiye");
            }
            b.setFeatured(true);
            b.setFeaturedUntil(until);
        } else {
            b.setFeatured(false);
            b.setFeaturedUntil(null);
        }
        return toAdmin(businessRepository.save(b));
    }

    @Transactional
    public AdminBusinessResponse setVerified(Long id, VerifiedRequest req) {
        Business b = find(id);
        b.setVerified(req.verified());
        return toAdmin(businessRepository.save(b));
    }

    private Business find(Long id) {
        return businessRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Business nahi mili"));
    }

    private AdminBusinessResponse toAdmin(Business b) {
        AppUser o = b.getOwner();
        return new AdminBusinessResponse(businessService.toResponse(b), o.getId(), o.getName(), o.getMobile());
    }
}