package com.apnaburhanpur.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "business_photo")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class BusinessPhoto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "business_id", nullable = false)
    private Business business;

    @Column(nullable = false, length = 255)
    private String url;

    @Builder.Default
    @Column(nullable = false)
    private int sortOrder = 0;
}