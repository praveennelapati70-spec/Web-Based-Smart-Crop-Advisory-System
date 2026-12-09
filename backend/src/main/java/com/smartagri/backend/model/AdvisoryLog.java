package com.smartagri.backend.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "advisory_logs")
public class AdvisoryLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String location;

    @Column(length = 50)
    private String season;

    @Column(name = "soil_type", length = 50)
    private String soilType;

    @Column(name = "recommended_crop", length = 100)
    private String recommendedCrop;

    private String fertilizer;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt = Instant.now();

    public AdvisoryLog() {}

    public AdvisoryLog(String location, String season, String soilType, String recommendedCrop, String fertilizer) {
        this.location = location;
        this.season = season;
        this.soilType = soilType;
        this.recommendedCrop = recommendedCrop;
        this.fertilizer = fertilizer;
    }

    public Long getId() { return id; }
    public String getLocation() { return location; }
    public String getSeason() { return season; }
    public String getSoilType() { return soilType; }
    public String getRecommendedCrop() { return recommendedCrop; }
    public String getFertilizer() { return fertilizer; }
    public Instant getCreatedAt() { return createdAt; }
}
