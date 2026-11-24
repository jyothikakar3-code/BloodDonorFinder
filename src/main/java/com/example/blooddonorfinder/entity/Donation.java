package com.example.blooddonorfinder.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "donations", indexes = {
    @Index(name = "idx_donations_donor_date", columnList = "donor_id, donation_date"),
    @Index(name = "idx_donations_request", columnList = "request_id")
})
public class Donation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "donor_id", nullable = false)
    private Donor donor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "request_id")
    private BloodRequest bloodRequest;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "hospital_id")
    private Hospital hospital;

    @Column(name = "donation_date", nullable = false)
    private LocalDate donationDate;

    @Column(name = "units_donated", nullable = false)
    private int unitsDonated;

    @Column(length = 500)
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recorded_by_user_id")
    private User recordedBy;

    @Column(name = "recorded_at", nullable = false, updatable = false)
    private Instant recordedAt;

    protected Donation() {
    }

    public Donation(Donor donor, BloodRequest bloodRequest, Hospital hospital,
                    LocalDate donationDate, int unitsDonated, String notes) {
        this(donor, bloodRequest, hospital, donationDate, unitsDonated, notes, null);
    }

    public Donation(Donor donor, BloodRequest bloodRequest, Hospital hospital,
                    LocalDate donationDate, int unitsDonated, String notes, User recordedBy) {
        this.donor = donor;
        this.bloodRequest = bloodRequest;
        this.hospital = hospital;
        this.donationDate = donationDate;
        this.unitsDonated = unitsDonated;
        this.notes = notes;
        this.recordedBy = recordedBy;
    }

    @PrePersist
    void setRecordedAt() {
        if (recordedAt == null) {
            recordedAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Donor getDonor() {
        return donor;
    }

    public BloodRequest getBloodRequest() {
        return bloodRequest;
    }

    public Hospital getHospital() {
        return hospital;
    }

    public LocalDate getDonationDate() {
        return donationDate;
    }

    public int getUnitsDonated() {
        return unitsDonated;
    }

    public String getNotes() {
        return notes;
    }

    public User getRecordedBy() {
        return recordedBy;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }
}
