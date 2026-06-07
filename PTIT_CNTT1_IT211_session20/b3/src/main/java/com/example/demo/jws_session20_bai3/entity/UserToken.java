package com.example.demo.jws_session20_bai3.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "user_tokens")
public class UserToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "refresh_token", nullable = false, unique = true, length = 1200)
    private String refreshToken;

    @Column(name = "is_revoked", nullable = false)
    private boolean revoked;

    @Column(name = "is_expired", nullable = false)
    private boolean expired;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    protected UserToken() {
    }

    private UserToken(String refreshToken, AppUser user) {
        this.refreshToken = refreshToken;
        this.user = user;
        this.revoked = false;
        this.expired = false;
    }

    public static UserToken active(String refreshToken, AppUser user) {
        return new UserToken(refreshToken, user);
    }

    public Long getId() {
        return id;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public boolean isRevoked() {
        return revoked;
    }

    public boolean isExpired() {
        return expired;
    }

    public AppUser getUser() {
        return user;
    }

    public boolean isActive() {
        return !revoked && !expired;
    }

    public UserToken revoke() {
        this.revoked = true;
        return this;
    }

    public UserToken expire() {
        this.expired = true;
        return this;
    }
}
