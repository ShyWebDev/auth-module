package com.dev.hobby.application.auth;

import java.time.ZonedDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.dev.hobby.domain.auth.LogoutUseCase;
import com.dev.hobby.domain.auth.LoginUseCase;
import com.dev.hobby.domain.auth.RefreshTokenUseCase;
import com.dev.hobby.domain.auth.ValidateTokenUseCase;
import com.dev.hobby.domain.auth.model.RefreshToken;
import com.dev.hobby.domain.exception.GlobalRuntimeException;
import com.dev.hobby.domain.model.User;
import com.dev.hobby.domain.validation.EmailValidation;
import com.dev.hobby.outbound.adapter.UserAdapter;
import com.dev.hobby.outbound.token.RefreshTokenAdapter;
import org.springframework.stereotype.Service;

/**
 * 인증/인가 서비스
 * - 로그인/로그아웃
 * - 토큰 생성/검증/갱신
 * - JWT 기반 인증
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class LoginService implements LoginUseCase, RefreshTokenUseCase, ValidateTokenUseCase {
    private final UserAdapter userAdapter;
    private final RefreshTokenAdapter refreshTokenAdapter;
    //private final PasswordEncoder passwordEncoder;
    private final EmailValidation emailValidation;

    private static final int MAX_DEVICE_COUNT = 3;

    // JWT 설정 (application.yml에서 주입 가능)
    private static final long ACCESS_TOKEN_VALIDITY_SECONDS = 3600;      // 1시간
    private static final long REFRESH_TOKEN_VALIDITY_SECONDS = 1209600;  // 14일

    // ========================================
    // 로그인
    // ========================================

    /**
     * 사용자 로그인
     * - 이메일/비밀번호 인증
     * - JWT Access Token + Refresh Token 발급
     *
     * @param command 로그인 명령
     * @return 로그인 결과 (토큰 포함)
     * @throws GlobalRuntimeException 인증 실패 시
     */
    @Override
    public LoginResult login(LoginUseCase.LoginCommand command) {
        log.debug("Login attempt - Email: {}", command.email());

        // 1. 이메일 정규화
        String normalizedEmail = emailValidation.normalize(command.email());

        // 2. 사용자 조회
        User user = userAdapter.findByEmail(normalizedEmail)
                .orElseThrow(() -> {
                    log.warn("Login failed - User not found: {}", command.email());
                    return new GlobalRuntimeException("auth.invalid.credentials",
                                                      Map.of("email", command.email()));
                });

        // 3. 비밀번호 검증
/*        if (!passwordEncoder.matches(command.password(), user.getPassword())) {
            log.warn("Login failed - Invalid password: {}", command.email());

            // 실패 카운트 증가 (선택적)
            incrementFailedLoginAttempts(user);

            throw new GlobalRuntimeException("auth.invalid.credentials",
                                             Map.of("email", command.email()));
        }*/

        // 4. 계정 상태 확인 (선택적)
        validateAccountStatus(user);

        // 7. 로그인 성공 처리
        updateLastLoginInfo(user, command.clientIp());
        resetFailedLoginAttempts(user);

        log.info("Login successful - UserId: {}, Email: {}", user.getUserUniqueId(), user.getEmail());

        return new LoginUseCase.LoginResult(
                user.getUserUniqueId(),
                user.getEmail(),
                user.getRole()
        );
    }

    @Override
    public SaveRefreshTokenResult saveRefreshToken(SaveRefreshTokenCommand command) {
        limitDeviceCount(command.userUniqueId());

        ZonedDateTime expiresDatetime = ZonedDateTime.now()
                .plusSeconds(REFRESH_TOKEN_VALIDITY_SECONDS);

        RefreshToken refreshToken = RefreshToken.builder()
                .token(command.refreshToken())
                .userUniqueId(command.userUniqueId())
                .expiresDatetime(expiresDatetime)
                .clientIp(command.clientIp())
                //.userAgent(command.userAgent())
                .build();

        RefreshToken savedRefreshToken = refreshTokenAdapter.save(refreshToken);

        return new SaveRefreshTokenResult(
                savedRefreshToken.getToken(),
                savedRefreshToken.getExpiresDatetime(),
                REFRESH_TOKEN_VALIDITY_SECONDS);
    }

    private void limitDeviceCount(String userUniqueId) {
        List<RefreshToken> existingTokens =
                refreshTokenAdapter.findByUserUniqueId(userUniqueId);

        if (existingTokens.size() >= MAX_DEVICE_COUNT) {
            RefreshToken oldest = existingTokens.stream()
                    .min(Comparator.comparing(RefreshToken::getCreateDatetime))
                    .orElseThrow();

            refreshTokenAdapter.deleteByToken(oldest.getToken());
        }
    }

    // ========================================
    // 토큰 갱신
    // ========================================

    /**
     * Access Token 갱신
     * - Refresh Token으로 새로운 Access Token 발급
     * - Refresh Token Rotation (보안 강화)
     *
     * @param command 토큰 갱신 명령
     * @return 새로운 토큰들
     * @throws GlobalRuntimeException Refresh Token이 유효하지 않을 때
     */
    public RefreshTokenUseCase.RefreshTokenResult refreshToken(RefreshTokenUseCase.RefreshTokenCommand command) {
        log.debug("Token refresh attempt");

        // 1. Refresh Token 조회
        RefreshToken refreshToken = refreshTokenAdapter.findByToken(command.refreshToken())
                .orElseThrow(() -> {
                    log.warn("Refresh token not found");
                    return new GlobalRuntimeException("auth.refresh.token.invalid");
                });

        // 2. 만료 확인
        if (refreshToken.isExpired()) {
            log.warn("Refresh token expired - UserId: {}", refreshToken.getUserUniqueId());
            refreshTokenAdapter.deleteByToken(refreshToken.getToken());
            throw new GlobalRuntimeException("auth.refresh.token.expired");
        }

        // 3. 사용자 조회
        User user = userAdapter.findById(refreshToken.getUserUniqueId())
                .orElseThrow(() -> {
                    log.error("User not found for refresh token - UserId: {}", refreshToken.getUserUniqueId());
                    return new GlobalRuntimeException("user.not.found",
                                                      Map.of("userUniqueId", refreshToken.getUserUniqueId()));
                });

        // 4. 계정 상태 확인
        validateAccountStatus(user);

        // 5. 새로운 Access Token 생성
        String newAccessToken = jwtTokenProvider.generateAccessToken(
                user.getUserUniqueId(),
                user.getEmail(),
                user.getRole()
                                                                    );

        // 6. Refresh Token Rotation (기존 토큰 삭제 후 새로 발급)
        refreshTokenRepository.delete(refreshToken);

        String newRefreshTokenValue = UUID.randomUUID().toString();
        RefreshToken newRefreshToken = RefreshToken.builder()
                .token(newRefreshTokenValue)
                .userUniqueId(user.getUserUniqueId())
                .expiresAt(LocalDateTime.now().plusSeconds(REFRESH_TOKEN_VALIDITY_SECONDS))
                .clientIp(command.clientIp())
                .userAgent(command.userAgent())
                .build();

        refreshTokenRepository.save(newRefreshToken);

        log.info("Token refresh successful - UserId: {}", user.getUserUniqueId());

        return new RefreshTokenUseCase.RefreshTokenResult(
                newAccessToken,
                "Bearer",
                ACCESS_TOKEN_VALIDITY_SECONDS,
                newRefreshTokenValue,
                REFRESH_TOKEN_VALIDITY_SECONDS,
                user.getUserUniqueId()
        );
    }

    // ========================================
    // 토큰 검증
    // ========================================

    /**
     * Access Token 검증
     * - JWT 서명 확인
     * - 만료 시간 확인
     * - 블랙리스트 확인
     *
     * @param command 토큰 검증 명령
     * @return 검증 결과 (사용자 정보 포함)
     * @throws GlobalRuntimeException 토큰이 유효하지 않을 때
     */
    @Override
    public ValidateTokenResult validateToken(ValidateTokenCommand command) {
        log.debug("사용자 유효성 확인 - userUniqueId: {}", command.userUniqueId());

        // 1. 사용자 조회
        User user = userAdapter.findById(command.())
                .orElse(null);

        if (user == null) {
            log.warn("사용자를 찾을 수 없음 - userUniqueId: {}", command.userUniqueId());
            return new ValidateTokenResult(false, "USER_NOT_FOUND");
        }

        // 2. 사용자 상태 확인
        if (!user.isActive()) {
            log.warn("비활성화된 계정 - userUniqueId: {}", command.userUniqueId());
            return new ValidateTokenResult(false, "USER_INACTIVE");
        }

        if (user.isLocked()) {
            log.warn("잠긴 계정 - userUniqueId: {}", command.userUniqueId());
            return new ValidateTokenResult(false, "USER_LOCKED");
        }

        // 3. 유효함
        log.info("사용자 유효성 확인 성공 - userUniqueId: {}", command.userUniqueId());
        return new ValidateTokenResult(true, null);
    }

    /**
     * 계정 상태 확인
     * - 계정 잠금
     * - 계정 비활성화
     * - 이메일 미인증
     */
    private void validateAccountStatus(User user) {
        // 이메일 미인증 확인 (선택적)
        if (!user.isEmailVerified()) {
            log.warn("Email not verified - UserId: {}", user.getUserUniqueId());
            throw new GlobalRuntimeException("auth.email.not.verified",
                                             Map.of("userId", user.getUserUniqueId()));
        }
    }

    /**
     * 토큰 마스킹 (로깅용)
     */
    private String maskToken(String token) {
        if (token == null || token.length() <= 10) {
            return "***";
        }
        return token.substring(0, 10) + "...***";
    }
}
