package com.dev.hobby.domain.validation;

public interface EmailValidation {
    /**
     * 이메일 유효성 검증
     *
     * @param email 검증할 이메일
     */
    void validate(String email);

    /**
     * 이메일 정규화
     * @param email 정규화할 이메일
     * @return 정규화된 이메일 (null 입력 시 null 반환)
     */
    default String normalize(String email) {
        if (email == null) {
            return null;
        }
        return email.trim().toLowerCase();
    }
}
