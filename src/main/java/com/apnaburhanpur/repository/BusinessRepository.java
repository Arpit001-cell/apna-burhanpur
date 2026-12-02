package com.apnaburhanpur.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.apnaburhanpur.entity.Business;
import com.apnaburhanpur.entity.BusinessStatus;

public interface BusinessRepository extends JpaRepository<Business, Long> {

    List<Business> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);

    Optional<Business> findByIdAndOwnerId(Long id, Long ownerId);

    boolean existsByCityIdAndSlug(Long cityId, String slug);

    List<Business> findByStatusOrderByCreatedAtAsc(BusinessStatus status);

    List<Business> findAllByOrderByCreatedAtDesc();

    @Query("""
            select b from Business b
            where b.status = com.apnaburhanpur.entity.BusinessStatus.LIVE
              and b.city.slug = :citySlug
              and (:category = '' or b.category.slug = :category)
              and (:area = '' or b.area.id = :areaId)
              and (:q = '' or lower(b.name) like lower(concat('%', :q, '%'))
                           or lower(b.description) like lower(concat('%', :q, '%')))
            order by case when b.featured = true and (b.featuredUntil is null or b.featuredUntil >= :today)
                          then 0 else 1 end,
                     b.createdAt desc
            """)
    Page<Business> searchLive(@Param("citySlug") String citySlug,
                              @Param("category") String category,
                              @Param("area") String area,
                              @Param("areaId") Long areaId,
                              @Param("q") String q,
                              @Param("today") LocalDate today,
                              Pageable pageable);

    Optional<Business> findByCity_SlugAndSlugAndStatus(String citySlug, String slug, BusinessStatus status);
    @Query("""
            select b from Business b
            where b.status = com.apnaburhanpur.entity.BusinessStatus.LIVE
              and b.city.slug = :citySlug
              and b.featured = true
              and (b.featuredUntil is null or b.featuredUntil >= :today)
            order by b.createdAt desc
            """)
    List<Business> findFeaturedLive(@Param("citySlug") String citySlug,
                                    @Param("today") LocalDate today,
                                    Pageable pageable);
}