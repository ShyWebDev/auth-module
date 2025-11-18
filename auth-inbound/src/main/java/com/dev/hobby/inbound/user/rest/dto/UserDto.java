package com.dev.hobby.inbound.user.rest.dto;

import java.time.ZonedDateTime;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.annotation.Nullable;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import com.dev.hobby.inbound.global.annotation.PayloadVersion;
import com.dev.hobby.inbound.global.constants.PageDefaults;
import com.dev.hobby.inbound.global.dto.ActionDto;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 사용자 관련 DTO 모음
 * <p>
 * 사용자 도메인의 Request/Response DTO 를 네임스페이스로 그룹화한 Utility 클래스입니다.
 * </p>
 */
public final class UserDto {

    /**
     * Validation 메시지 키
     */
    public static final class ValidationMessages {
        public static final String EMAIL_REQUIRED = "validation.common.email.required";
        public static final String EMAIL_INVALID = "validation.email.invalid";
        public static final String EMAIL_SIZE = "validation.common.email.size";

        public static final String PASSWORD_REQUIRED = "validation.common.password.required";
        public static final String PASSWORD_SIZE = "validation.common.password.size";
        public static final String PASSWORD_PATTERN = "validation.common.password.pattern";

        public static final String BATCH_EMPTY = "validation.batch.empty";
        public static final String BATCH_SIZE = "validation.batch.size";

        private ValidationMessages() {
            throw new UnsupportedOperationException("Utility class");
        }
    }

    /**
     * Validation 패턴
     */
    public static final class ValidationPatterns {
        /**
         * 비밀번호 패턴: 대소문자, 숫자, 특수문자 포함
         */
        public static final String PASSWORD = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]+$";

        private ValidationPatterns() {
            throw new UnsupportedOperationException("Utility class");
        }
    }

    /**
     * Validation 제약 조건
     */
    public static final class ValidationConstraints {
        public static final int EMAIL_MIN_LENGTH = 5;
        public static final int EMAIL_MAX_LENGTH = 254;

        public static final int PASSWORD_MIN_LENGTH = 8;
        public static final int PASSWORD_MAX_LENGTH = 100;

        public static final int BATCH_MIN_SIZE = 1;
        public static final int BATCH_MAX_SIZE = 5000;

        private ValidationConstraints() {
            throw new UnsupportedOperationException("Utility class");
        }
    }

    // ============================================================
    // Utility class - 인스턴스 생성 방지
    // ============================================================
    private UserDto() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    /**
     * 사용자 정보 응답
     * <p>
     * 사용자의 기본 정보를 반환합니다.
     * HATEOAS 링크를 포함할 수 있습니다.
     * </p>
     *
     * @param userUniqueId   사용자 고유 ID
     * @param email          이메일 주소
     * @param role           사용자 역할 (예: USER, ADMIN)
     * @param createDateTime 생성 일시
     * @param editDateTime   수정 일시
     * @param links          HATEOAS 링크 목록
     */
    @PayloadVersion("1.0")
    @Schema(name = "UserResponse", description = "사용자 정보 응답")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record UserResponse(
            @Schema(description = "사용자 고유 ID")
            String userUniqueId,
            @Schema(description = "이메일", example = "user@example.com")
            String email,
            @Schema(description = "사용자 역할"
                    , example = "USER"
                    , allowableValues = {"USER", "ADMIN"})
            String role,
            @Schema(description = "생성 일시", example = "2025-10-29T18:00:00.000+09:00")
            ZonedDateTime createDateTime,
            @Schema(description = "수정 일시", example = "2025-10-29T18:00:00.000+09:00")
            ZonedDateTime editDateTime,
            @Schema(description = "HATEOAS 링크 목록")
            List<ActionDto> links
    ) {
    }

    /**
     * 커서 기반 검색 생성 응답
     * <p>
     * 비동기 검색 쿼리 생성 시 반환되는 정보입니다.
     * </p>
     *
     * @param queryId          쿼리 고유 ID
     * @param createDateTime   생성 일시
     * @param expiresDateTime  만료 일시
     */
    @Schema(name = "CreateSearchesUserCursorResponse", description = "검색 쿼리 생성 응답")
    public record CreateSearchesUserCursorResponse(
            @Schema(description = "쿼리 고유 ID", example = "query-123e4567")
            String queryId,

            @Schema(description = "생성 일시", example = "2025-10-29T18:00:00.000+09:00")
            ZonedDateTime createDateTime,

            @Schema(description = "만료 일시", example = "2025-10-29T19:00:00.000+09:00")
            ZonedDateTime expiresDateTime
    ) {
    }

    /**
     * 오프셋 기반 페이징 응답
     * <p>
     * 페이지 번호 기반의 목록 조회 결과입니다.
     * </p>
     *
     * @param <T>     컨텐츠 타입
     * @param page    페이지 메타데이터
     * @param content 조회된 데이터 목록
     */
    @Schema(name = "GetUsersResponse", description = "사용자 목록 응답 (오프셋 페이징)")
    public record GetUsersResponse<T>(
            @Schema(description = "페이지 정보")
            PageResponse page,

            @Schema(description = "사용자 목록")
            List<T> content
    ) {
    }

    /**
     * 페이지 메타데이터
     * <p>
     * 오프셋 기반 페이징의 메타 정보입니다.
     * </p>
     *
     * @param size          페이지 크기
     * @param number        현재 페이지 번호 (0부터 시작)
     * @param totalElements 전체 항목 수
     * @param totalPages    전체 페이지 수
     */
    @Schema(name = "PageResponse", description = "페이지 메타데이터")
    public record PageResponse(
            @Schema(description = "페이지 크기", example = PageDefaults.DEFAULT_PAGE_STR)
            long size,

            @Schema(description = "현재 페이지 번호 (0부터 시작)", example = PageDefaults.DEFAULT_PAGE_STR)
            long number,

            @Schema(description = "전체 항목 수", example = PageDefaults.MAX_SIZE_STR)
            long totalElements,

            @Schema(description = "전체 페이지 수", example = PageDefaults.MAX_SIZE_STR)
            long totalPages
    ) {
    }

    /**
     * 커서 기반 페이징 응답
     * <p>
     * 커서 기반의 목록 조회 결과입니다.
     * 무한 스크롤 등에 적합합니다.
     * </p>
     *
     * @param <T>     컨텐츠 타입
     * @param cursor  커서 메타데이터
     * @param content 조회된 데이터 목록
     */
    @Schema(name = "GetSearchesUserCursorResponse", description = "사용자 검색 결과 (커서 페이징)")
    public record GetSearchesUserCursorResponse<T>(
            @Schema(description = "커서 정보")
            CursorResponse cursor,

            @Schema(description = "사용자 목록")
            List<T> content
    ) {
    }

    /**
     * 커서 메타데이터
     * <p>
     * 커서 기반 페이징의 메타 정보입니다.
     * </p>
     *
     * @param cursor     현재 커서 값
     * @param nextCursor 다음 페이지 커서 (없으면 null)
     * @param hasNext    다음 페이지 존재 여부
     * @param size       조회된 항목 수
     */
    @Schema(name = "CursorResponse", description = "커서 메타데이터")
    public record CursorResponse(
            @Schema(description = "현재 커서", example = "eyJpZCI6MTIzfQ==")
            String cursor,

            @Schema(description = "다음 페이지 커서",
                    example = "eyJpZCI6MTMzfQ==",
                    nullable = true)
            @Nullable String nextCursor,

            @Schema(description = "다음 페이지 존재 여부", example = "true")
            boolean hasNext,

            @Schema(description = "조회된 항목 수", example = PageDefaults.DEFAULT_SIZE_STR)
            int size
    ) {
    }

    /**
     * 사용자 생성 요청
     * <p>
     * 새로운 사용자를 생성하기 위한 정보입니다.
     * </p>
     *
     * @param email    이메일 주소 (5-254자)
     * @param password 비밀번호 (8-100자, 복잡도 규칙 적용)
     */
    @Schema(name = "CreateUserRequest", description = "사용자 생성 요청")
    public record CreateUserRequest(
            @Schema(description = "이메일",
                    example = "user@example.com",
                    requiredMode = Schema.RequiredMode.REQUIRED)
            @NotBlank(message = ValidationMessages.EMAIL_REQUIRED)
            @Email(message = ValidationMessages.EMAIL_INVALID)
            @Size(min = ValidationConstraints.EMAIL_MIN_LENGTH,
                    max = ValidationConstraints.EMAIL_MAX_LENGTH,
                    message = ValidationMessages.EMAIL_SIZE)
            String email,

            @Schema(description = "비밀번호 (대소문자, 숫자, 특수문자 포함 8-100자)",
                    example = "P@ssw0rd123",
                    requiredMode = Schema.RequiredMode.REQUIRED)
            @NotBlank(message = ValidationMessages.PASSWORD_REQUIRED)
            @Size(min = ValidationConstraints.PASSWORD_MIN_LENGTH,
                    max = ValidationConstraints.PASSWORD_MAX_LENGTH,
                    message = ValidationMessages.PASSWORD_SIZE
            )
            @Pattern(regexp = ValidationPatterns.PASSWORD, message = ValidationMessages.PASSWORD_PATTERN)
            String password
    ) {
    }

    /**
     * 사용자 일괄 생성 요청
     *
     * @param users 생성할 사용자 목록 (1-5000개)
     */
    @Schema(name = "BatchCreateRequest", description = "사용자 일괄 생성 요청")
    public record BatchCreateRequest(
            @Schema(description = "생성할 사용자 목록 (최대 5000개)", requiredMode = Schema.RequiredMode.REQUIRED)
            @NotEmpty(message = ValidationMessages.BATCH_EMPTY)
            @Size(min = ValidationConstraints.BATCH_MIN_SIZE,
                    max = ValidationConstraints.BATCH_MAX_SIZE,
                    message = ValidationMessages.BATCH_SIZE
            )
            @Valid
            List<CreateUserRequest> users
    ) {
    }

    /**
     * 사용자 수정 요청
     * <p>
     * 사용자 정보를 수정합니다.
     * 제공된 필드만 업데이트됩니다.
     * </p>
     *
     * @param password 새 비밀번호 (선택, 8-100자)
     * @param role     새 역할 (선택)
     */
    @Schema(name = "UpdateRequest", description = "사용자 수정 요청")
    public record UpdateRequest(
            @Schema(
                    description = "비밀번호 (대소문자, 숫자, 특수문자 포함 8-100자)",
                    example = "NewP@ss123",
                    nullable = true
            )
            @Nullable
            @Size(min = ValidationConstraints.PASSWORD_MIN_LENGTH,
                    max = ValidationConstraints.PASSWORD_MAX_LENGTH,
                    message = ValidationMessages.PASSWORD_SIZE)
            @Pattern(regexp = ValidationPatterns.PASSWORD, message = ValidationMessages.PASSWORD_PATTERN)
            String password,
            @Schema(description = "사용자 역할",
                    example = "ADMIN",
                    allowableValues = {"USER", "ADMIN"},
                    nullable = true)
            @Nullable
            String role
    ) {
        /**
         * 비밀번호 변경 여부 확인
         *
         * @return 비밀번호가 제공되었고 비어있지 않으면 true
         */
        public boolean hasPasswordChange() {
            return password != null && !password.isBlank();
        }

        /**
         * 역할 변경 여부 확인
         *
         * @return 역할이 제공되었고 비어있지 않으면 true
         */
        public boolean hasRoleChange() {
            return role != null && !role.isBlank();
        }

        /**
         * 변경 사항 존재 여부 확인
         * <p>
         * 최소 하나의 필드가 변경되어야 유효한 요청입니다.
         * </p>
         *
         * @return 변경할 필드가 하나라도 있으면 true
         */
        public boolean hasAnyChange() {
            return hasPasswordChange() || hasRoleChange();
        }
    }

    /**
     * 사용자 검색 조건
     * <p>
     * 사용자 목록을 필터링하기 위한 검색 조건입니다.
     * </p>
     *
     * @param role              역할 필터 (선택)
     * @param lastLoginDateTime 최종 로그인 일시 필터 (선택)
     */
    @Schema(name = "UserSearchRequest", description = "사용자 검색 조건")
    public record UserSearchRequest(
            @Schema(description = "역할 필터"
                    , example = "USER"
                    , nullable = true)
            @Nullable String role,

            @Schema(description = "최종 로그인 일시 (이후)"
                    , example = "2025-01-01T00:00:00.000+09:00"
                    , nullable = true)
            @Nullable ZonedDateTime lastLoginDateTime
    ) {
    }

    /**
     * 커서 기반 검색 생성 요청
     * <p>
     * 비동기 검색 쿼리를 생성합니다.
     * </p>
     *
     * @param userSearchRequest 검색 조건
     */
    @Schema(name = "CreateSearchesUserCursorRequest", description = "검색 쿼리 생성 요청")
    public record CreateSearchesUserCursorRequest(
            @Schema(description = "사용자 검색 조건", requiredMode = Schema.RequiredMode.REQUIRED)
            @Valid
            UserSearchRequest userSearchRequest
    ) {
    }
}
