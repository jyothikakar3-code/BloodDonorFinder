package com.example.blooddonorfinder.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(name = "request_responses",
    uniqueConstraints = @UniqueConstraint(name = "uk_response_request_donor", columnNames = {"request_id", "donor_id"}),
    indexes = {
        @Index(name = "idx_responses_request_status", columnList = "request_id, status"),
        @Index(name = "idx_responses_donor", columnList = "donor_id")
    })
public class RequestResponse {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id", nullable = false)
    private BloodRequest bloodRequest;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "donor_id", nullable = false)
    private Donor donor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ResponseStatus status = ResponseStatus.PENDING;

    @Column(length = 500)
    private String message;

    @Column(name = "responded_at", nullable = false, updatable = false)
    private Instant respondedAt;

    protected RequestResponse() {
    }

    public RequestResponse(BloodRequest bloodRequest, Donor donor, String message) {
        this.bloodRequest = bloodRequest;
        this.donor = donor;
        this.message = message;
    }

    @PrePersist
    void setRespondedAt() {
        if (respondedAt == null) {
            respondedAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public BloodRequest getBloodRequest() {
        return bloodRequest;
    }

    public Donor getDonor() {
        return donor;
    }

    public ResponseStatus getStatus() {
        return status;
    }

    public void setStatus(ResponseStatus status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public Instant getRespondedAt() {
        return respondedAt;
    }
}
