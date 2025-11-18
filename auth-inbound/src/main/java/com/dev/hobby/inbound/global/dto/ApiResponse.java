package com.dev.hobby.inbound.global.dto;


import java.util.List;

import jakarta.annotation.Nullable;

import com.dev.hobby.inbound.global.config.ApiResponseAdvice;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 표준 API 응답 래퍼
 * <p>
 * 모든 REST API 응답을 일관된 형식으로 래핑하는 불변 Record 클래스입니다.
 * HATEOAS Level 3를 지원하며, 성공/실패 응답을 통일된 구조로 제공합니다.
 * </p>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(String status,
        String version,
        String datetime,
        Double duration,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        T payload,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        List<ActionDto> links,
        @JsonInclude(JsonInclude.Include.NON_NULL)
        List<ErrorDetail> errors) {
    // ========== 성공 응답 ==========

    /**
     * 성공 응답 생성 (HATEOAS 액션 링크 포함)
     * <p>
     * 응답 데이터와 함께 클라이언트가 수행할 수 있는 액션 링크를 제공합니다.
     * </p>
     *
     * @param <T>     응답 데이터 타입
     * @param payload 응답 데이터
     * @param actions HATEOAS 액션 링크 목록
     * @return 성공 응답
     */
    public static <T> ApiResponse<T> success(@Nullable T payload, @Nullable List<ActionDto> actions) {
        return new ApiResponse<>("SUCCESS",
                null,  // ApiResponseAdvice 에서 주입
                null,  // ApiResponseAdvice 에서 주입
                null,  // ApiResponseAdvice 에서 주입
                payload,
                actions,
                null);
    }

    /**
     * 성공 응답 생성 (액션 링크 없음)
     * <p>
     * 단순한 데이터 조회 등 HATEOAS 링크가 필요 없는 경우 사용합니다.
     * </p>
     *
     * @param <T>     응답 데이터 타입
     * @param payload 응답 데이터
     * @return 성공 응답
     */
    public static <T> ApiResponse<T> success(T payload) {
        return success(payload, null);
    }

    /**
     * 에러 응답 생성 (단일 에러)
     * <p>
     * 하나의 에러만 발생한 경우 사용합니다.
     * </p>
     *
     * @param <T>   응답 데이터 타입 (일반적으로 Void)
     * @param error 에러 상세 정보
     * @return 에러 응답
     */
    public static <T> ApiResponse<T> error(ErrorDetail error) {
        return new ApiResponse<>("ERROR",
                null,
                null,
                null,
                null,
                null,
                List.of(error));
    }

    /**
     * 에러 응답 생성 (여러 에러)
     * <p>
     * Validation 실패 등 여러 에러가 동시에 발생한 경우 사용합니다.
     * </p>
     *
     * @param <T>    응답 데이터 타입 (일반적으로 Void)
     * @param errors 에러 상세 정보 목록
     * @return 에러 응답
     */
    public static <T> ApiResponse<T> errors(List<ErrorDetail> errors) {
        return new ApiResponse<>("ERROR",
                null,
                null,
                null,
                null,
                null,
                errors);
    }

    /**
     * 에러 응답 생성 (간편 버전)
     * <p>
     * 에러 코드와 메시지를 직접 전달하여 빠르게 에러 응답을 생성합니다.
     * </p>
     *
     * @param <T>     응답 데이터 타입 (일반적으로 Void)
     * @param code    에러 코드 (예: "USER_NOT_FOUND")
     * @param message 에러 메시지 (예: "사용자를 찾을 수 없습니다.")
     * @return 에러 응답
     */
    public static <T> ApiResponse<T> error(String code, String message) {
        ErrorDetail error = new ErrorDetail(code, message);
        return error(error);
    }

    /**
     * 메타데이터 주입
     * <p>
     * {@link ApiResponseAdvice}에서 호출하여
     * 응답에 버전, 타임스탬프, 처리 시간을 자동으로 추가합니다.
     * </p>
     * <p>
     * Record 는 불변 객체이므로 새로운 인스턴스를 생성하여 반환합니다.
     * </p>
     *
     * @param version  API 버전 (예: "1.0.0")
     * @param datetime ISO-8601 타임스탬프
     * @param duration 처리 시간 (초 단위)
     * @return 메타데이터가 주입된 새 ApiResponse 인스턴스
     */
    public ApiResponse<T> withMeta(String version, String datetime, double duration) {
        return new ApiResponse<>(this.status,
                version,
                datetime,
                duration,
                this.payload,
                this.links,
                this.errors);
    }

    /**
     * 에러 상세 정보
     * <p>
     * 개별 에러의 원인을 설명하는 불변 Record 입니다.
     * </p>
     *
     * @param code    에러 코드 (예: "USER_NOT_FOUND", "VALIDATION_ERROR")
     * @param message 사용자 친화적 에러 메시지
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ErrorDetail(String code, String message) {
    }
}