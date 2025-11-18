package com.dev.hobby.outbound.entity;

import java.time.ZonedDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;

@Entity
@Table(name = "users")
@DynamicInsert
@DynamicUpdate
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
public class UserEntity {
    /**
     * 순서 보장 필드 (커서 페이징용)
     * - Auto Increment
     * - 순서가 보장되는 숫자형 필드
     */
    @Id
    @Column(name = "sequence_id", nullable = false, unique = true)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long sequenceId;

    @Column(name = "user_unique_id", length = 36)
    private String userUniqueId;

    @Column(nullable = false, unique = true, length = 100)
    @Email
    @NotBlank
    private String email;

    @Column(nullable = false)
    @NotBlank
    private String password;

    @Column(nullable = false, length = 20)
    private String role;

    @Column(name = "email_verified")
    private boolean emailVerified;

    @Column(name = "create_date_time", nullable = false, updatable = false)
    private ZonedDateTime createDateTime;

    @Column(name = "edit_date_time")
    private ZonedDateTime editDateTime;

    @Column(name = "last_login_date_time")
    private ZonedDateTime lastLoginDateTime;

    @PrePersist
    protected void onCreate() {
        createDateTime = ZonedDateTime.now();
        editDateTime = ZonedDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        editDateTime = ZonedDateTime.now();
    }

    // 비즈니스 메서드
    public void updateLastLoginAt() {
        this.lastLoginDateTime = ZonedDateTime.now();
    }

    public void verifyEmail() {
        this.emailVerified = true;
    }

    public void changePassword(String newPassword) {
        this.password = newPassword;
    }
}
