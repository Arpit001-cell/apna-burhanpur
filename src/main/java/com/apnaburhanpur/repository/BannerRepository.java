package com.apnaburhanpur.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.apnaburhanpur.entity.Banner;
import com.apnaburhanpur.entity.BannerPlacement;

public interface BannerRepository extends JpaRepository<Banner, Long> {

    List<Banner> findAllByOrderByIdDesc();

    @Query("""
            select b from Banner b
            where b.active = true
              and (b.startDate is null or b.startDate <= :today)
              and (b.endDate is null or b.endDate >= :today)
            order by b.id desc
            """)
    List<Banner> findLive(@Param("today") LocalDate today);

    @Query("""
            select b from Banner b
            where b.active = true and b.placement = :placement
              and (b.startDate is null or b.startDate <= :today)
              and (b.endDate is null or b.endDate >= :today)
            order by b.id desc
            """)
    List<Banner> findLiveByPlacement(@Param("placement") BannerPlacement placement,
                                     @Param("today") LocalDate today);
}