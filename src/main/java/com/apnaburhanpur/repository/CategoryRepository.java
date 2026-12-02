package com.apnaburhanpur.repository;

import com.apnaburhanpur.entity.Category;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    Optional<Category> findBySlug(String slug);
    List<Category> findByActiveTrueOrderByNameAsc();
    boolean existsBySlug(String slug);
}