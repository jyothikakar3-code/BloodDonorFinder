package com.example.blooddonorfinder.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

/** Singleton row used to make initial administrator provisioning atomic. */
@Entity
@Table(name = "admin_bootstrap_state")
public class AdminBootstrapState {

    @Id
    private Byte id;

    @Column(name = "bootstrap_completed", nullable = false)
    private boolean bootstrapCompleted;

    @Column(name = "completed_at")
    private Instant completedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "completed_by_user_id")
    private User completedBy;

    protected AdminBootstrapState() {
    }

    public Byte getId() {
        return id;
    }

    public boolean isBootstrapCompleted() {
        return bootstrapCompleted;
    }

    public void complete(User user) {
        this.bootstrapCompleted = true;
        this.completedBy = user;
        this.completedAt = Instant.now();
    }
}
