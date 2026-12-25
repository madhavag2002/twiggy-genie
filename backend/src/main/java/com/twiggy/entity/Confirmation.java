package com.twiggy.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "confirmations")
public class Confirmation {

    @Id
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private String cartHash;      // fingerprint of exactly what the user was shown

    private boolean secondStep;   // true for the second yes on high-value orders

    @Column(nullable = false)
    private Instant expiresAt;

    private Instant usedAt;       // null until it is used or replaced

    protected Confirmation() {
        // needed by JPA
    }

    public Confirmation(String id, User user, String cartHash, boolean secondStep, Instant expiresAt) {
        this.id = id;
        this.user = user;
        this.cartHash = cartHash;
        this.secondStep = secondStep;
        this.expiresAt = expiresAt;
    }

    public void markUsed(Instant when) { this.usedAt = when; }

    public String getId() { return id; }
    public User getUser() { return user; }
    public String getCartHash() { return cartHash; }
    public boolean isSecondStep() { return secondStep; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getUsedAt() { return usedAt; }
}
