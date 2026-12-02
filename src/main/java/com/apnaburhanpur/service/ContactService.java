package com.apnaburhanpur.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.apnaburhanpur.dto.ContactRequest;
import com.apnaburhanpur.dto.ContactResponse;
import com.apnaburhanpur.entity.ContactMessage;
import com.apnaburhanpur.exception.ApiException;
import com.apnaburhanpur.exception.ResourceNotFoundException;
import com.apnaburhanpur.repository.ContactMessageRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ContactService {

    private final ContactMessageRepository repository;

    @Transactional
    public ContactResponse create(ContactRequest req) {
        String name = req.name() == null ? "" : req.name().trim();
        String email = req.email() == null ? "" : req.email().trim();
        String message = req.message() == null ? "" : req.message().trim();

        if (name.length() < 2 || name.length() > 80) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Naam 2 se 80 akshar ka ho");
        }
        if (email.length() > 120 || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Sahi email likhein");
        }
        if (message.length() < 5 || message.length() > 1000) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Message 5 se 1000 akshar ka ho");
        }

        ContactMessage saved = repository.save(
                ContactMessage.builder().name(name).email(email).message(message).build());
        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public List<ContactResponse> adminList() {
        return repository.findAllByOrderByCreatedAtDesc().stream().map(this::toDto).toList();
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException("Message nahi mila");
        }
        repository.deleteById(id);
    }

    private ContactResponse toDto(ContactMessage m) {
        return new ContactResponse(m.getId(), m.getName(), m.getEmail(), m.getMessage(), m.getCreatedAt());
    }
}