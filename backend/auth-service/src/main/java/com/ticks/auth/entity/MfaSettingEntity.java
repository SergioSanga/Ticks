package com.ticks.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "mfa_settings")
public class MfaSettingEntity extends Audit {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private UserEntity user;

    @Column(nullable = false)
    private boolean enabled = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MfaMethod method = MfaMethod.EMAIL;

    @Column(length = 255)
    private String email;

    public MfaSettingEntity() {}

    public MfaSettingEntity(UserEntity user) {
        this.user = user;
        this.email = user.getEmail();
    }

    public UUID getId() { return id; }
    public UserEntity getUser() { return user; }
    public boolean isEnabled() { return enabled; }
    public MfaMethod getMethod() { return method; }
    public String getEmail() { return email; }

    public void enable(MfaMethod method, String email) {
        this.enabled = true;
        this.method = method;
        this.email = email;
    }

    public void disable() {
        this.enabled = false;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        MfaSettingEntity that = (MfaSettingEntity) o;
        return id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    public enum MfaMethod {
        EMAIL
    }
}
