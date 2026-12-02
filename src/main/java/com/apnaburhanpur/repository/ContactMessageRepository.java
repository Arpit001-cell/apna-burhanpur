package com.apnaburhanpur.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.apnaburhanpur.entity.ContactMessage;

public interface ContactMessageRepository extends JpaRepository<ContactMessage, Long> {
    List<ContactMessage> findAllByOrderByCreatedAtDesc();
}