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

import java.time.Instant;

@Entity
@Table(name = "user_reports", indexes = {
    @Index(name = "idx_reports_status", columnList = "resolved"),
    @Index(name = "idx_reports_reporter", columnList = "reporter_id"),
    @Index(name = "idx_reports_reported_user", columnList = "reported_user_id")
})
public class Report {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reporter_id", nullable = false)
    private User reporter;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reported_user_id")
    private User reportedUser;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "request_id")
    private BloodRequest bloodRequest;

    @Column(nullable = false, length = 1000)
    private String reason;

    @Column(nullable = false)
    private boolean resolved;

    @Enumerated(EnumType.STRING)
    @Column(name = "moderation_status", nullable = false, length = 30)
    private ReportModerationStatus moderationStatus = ReportModerationStatus.PENDING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by_user_id")
    private User reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "moderation_note", length = 1000)
    private String moderationNote;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Report() {
    }

    public Report(User reporter, User reportedUser, BloodRequest bloodRequest, String reason) {
        this.reporter = reporter;
        this.reportedUser = reportedUser;
        this.bloodRequest = bloodRequest;
        this.reason = reason;
    }

    @PrePersist
    void setCreatedAt() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public User getReporter() {
        return reporter;
    }

    public User getReportedUser() {
        return reportedUser;
    }

    public BloodRequest getBloodRequest() {
        return bloodRequest;
    }

    public String getReason() {
        return reason;
    }

    public boolean isResolved() {
        return resolved;
    }

    public void setResolved(boolean resolved) {
        this.resolved = resolved;
        this.moderationStatus = resolved ? ReportModerationStatus.RESOLVED : ReportModerationStatus.PENDING;
    }

    public ReportModerationStatus getModerationStatus() {
        return moderationStatus;
    }

    public User getReviewedBy() {
        return reviewedBy;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public String getModerationNote() {
        return moderationNote;
    }

    public void moderate(ReportModerationStatus status, User reviewer, String note) {
        this.moderationStatus = status;
        this.resolved = status != ReportModerationStatus.PENDING;
        this.reviewedBy = reviewer;
        this.reviewedAt = Instant.now();
        this.moderationNote = note;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
