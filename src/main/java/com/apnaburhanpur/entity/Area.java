package com.apnaburhanpur.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "area", uniqueConstraints = @UniqueConstraint(columnNames = {"city_id", "name"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Area {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "city_id", nullable = false)
    private City city;

    @Column(nullable = false, length = 80)
    private String name;
}