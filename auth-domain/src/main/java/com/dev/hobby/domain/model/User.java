package com.dev.hobby.domain.model;

import java.time.ZonedDateTime;


import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;

import com.dev.hobby.domain.exception.GlobalRuntimeException;


@Data
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class User {
    private Long sequenceId;

    /**
     * 사용자 고유 ID (userUniqueId)
     */
    private String userUniqueId;

    /**
     * 이메일 (로그인 ID)
     */
    private String email;

    /**
     * 암호화된 비밀번호
     */
    private String password;
    /**
     * 사용자 역할 (USER, ADMIN 등)
     */
    private String role;

    /**
     * 이메일 인증 여부
     */
    private boolean emailVerified;

    /**
     * 생성 일시
     */
    private ZonedDateTime createDateTime;

    /**
     * 수정 일시
     */
    private ZonedDateTime editDateTime;

    /**
     * 수정 일시
     */
    private ZonedDateTime lastLoginDateTime;

    // ========================================
    // 비즈니스 메서드
    // ========================================

    /**
     * 비밀번호 변경
     *
     * @param newPassword 새 비밀번호 (암호화된 상태)
     */
    public void changePassword(String newPassword) {
        if (newPassword == null || newPassword.isBlank()) {
            throw new GlobalRuntimeException("validation.common.password.required");
        }
        this.password = newPassword;
        this.editDateTime = ZonedDateTime.now();
    }

    /**
     * 이메일 인증 처리
     */
    public void verifyEmail() {
        this.emailVerified = true;
        this.editDateTime = ZonedDateTime.now();
    }

    /**
     * 이메일 인증 취소
     */
    public void unVerifyEmail() {
        this.emailVerified = false;
        this.editDateTime = ZonedDateTime.now();
    }

    /**
     * 활성 사용자 확인 (이메일 인증 완료)
     *
     * @return 이메일 인증 완료된 경우 true
     */
    public boolean isActive() {
        return this.emailVerified;
    }
}
