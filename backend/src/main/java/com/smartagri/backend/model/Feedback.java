package com.smartagri.backend.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "feedback")
public class Feedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(columnDefinition = "TEXT")
    private String message;

    private Integer rating;

    @Column(name = "created_at", updatable = false)
    private Instant createdAt = Instant.now();

    public Feedback() {}

    public Feedback(String message, Integer rating) {
        this.message = message;
        this.rating = rating;
    }

    public Long getId() { return id; }
    public String getMessage() { return message; }
    public Integer getRating() { return rating; }
    public Instant getCreatedAt() { return createdAt; }
}
