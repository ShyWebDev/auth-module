package com.dev.hobby.inbound.auth.rest.dto;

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
 * 인증/인가 관련 DTO 모음
 * - 로그인/로그아웃
 * - 토큰 갱신/검증
 * - HATEOAS 링크 포함
 */
public final class AuthDto {

    /**
     * 로그인 요청
     */
    @PayloadVersion("1.0")
    @Schema(description = "로그인 요청")
    public record LoginRequest(
            @Schema(description = "이메일", example = "user@example.com")
            @NotBlank(message = "이메일은 필수입니다")
            @Email(message = "올바른 이메일 형식이 아닙니다")
            String email,

            @Schema(description = "비밀번호", example = "password123!")
            @NotBlank(message = "비밀번호는 필수입니다")
            @Size(min = 8, max = 100, message = "비밀번호는 8자 이상 100자 이하여야 합니다")
            String password
    ) {}

    /**
     * 로그인 응답
     */
    @PayloadVersion("1.0")
    @Schema(description = "로그인 응답")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record LoginResponse(
            @Schema(description = "액세스 토큰", example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...")
            String accessToken,

            @Schema(description = "토큰 타입", example = "Bearer")
            String tokenType,

            @Schema(description = "액세스 토큰 만료 시간 (초)", example = "3600")
            long expiresIn,

            @Schema(description = "리프레시 토큰", example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...")
            String refreshToken,

            @Schema(description = "리프레시 토큰 만료 시간 (초)", example = "604800")
            long refreshExpiresIn,

            @Schema(description = "사용자 고유 ID", example = "550e8400-e29b-41d4-a716-446655440000")
            String userUniqueId,

            @Schema(description = "이메일", example = "user@example.com")
            String email,

            @Schema(description = "역할", example = "USER")
            String role,

            @Schema(description = "HATEOAS 링크")
            List<ActionDto> links
    ) {
    }

    /**
     * 토큰 갱신 응답
     * (Request는 쿠키의 Refresh Token 사용)
     */
    @Schema(description = "토큰 갱신 응답")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record RefreshTokenResponse(
            @Schema(description = "새로운 액세스 토큰", example = "eyJhbGciOiJIUzI1NiIs...")
            String accessToken,

            @Schema(description = "토큰 타입", example = "Bearer")
            String tokenType,

            @Schema(description = "만료 시간 (초)", example = "3600")
            long expiresIn,

            @Schema(description = "HATEOAS 링크")
            List<ActionDto> links
    ) {
    }

    /**
     * 토큰 검증 응답
     * (Request는 Authorization 헤더의 토큰 사용)
     */
    @Schema(description = "토큰 검증 응답")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ValidateTokenResponse(
            @Schema(description = "토큰 유효 여부", example = "true")
            boolean isValid,

            @Schema(description = "사용자 고유 ID", example = "user-123")
            String userUniqueId,

            @Schema(description = "이메일", example = "user@example.com")
            String email,

            @Schema(description = "역할", example = "USER")
            String role,

            @Schema(description = "토큰 만료 시간", example = "2024-01-15T12:30:00")
            ZonedDateTime expiresDatetime,

            @Schema(description = "HATEOAS 링크")
            List<ActionDto> links
    ) {
    }
}
