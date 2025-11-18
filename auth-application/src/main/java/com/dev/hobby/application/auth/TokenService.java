package com.dev.hobby.application.auth;

import java.time.ZonedDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.dev.hobby.domain.auth.LoginUseCase;
import com.dev.hobby.domain.auth.LogoutUseCase;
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
public class TokenService {
    private final RefreshTokenAdapter refreshTokenAdapter;
    //private final PasswordEncoder passwordEncoder;


    private static final int MAX_DEVICE_COUNT = 3;

    // JWT 설정 (application.yml에서 주입 가능)
    private static final long ACCESS_TOKEN_VALIDITY_SECONDS = 3600;      // 1시간
    private static final long REFRESH_TOKEN_VALIDITY_SECONDS = 1209600;  // 14일

    public void logout(LogoutUseCase.LogoutCommand command) {
        log.info("로그아웃 시도 - refreshToken: {}", maskToken(command.refreshToken()));

        // Refresh Token 삭제
        boolean deleted = refreshTokenAdapter.deleteByToken(command.refreshToken());

        if (deleted) {
            log.info("로그아웃 성공 - refreshToken 삭제됨");
        } else {
            log.warn("로그아웃 실패 - refreshToken을 찾을 수 없음");
        }
    }

    public void logoutCurrentDevice(LogoutUseCase.LogoutCommand command) {
        log.info("로그아웃 시도 - clientIp: {}", command.clientIp());

        boolean deleted = refreshTokenAdapter.deleteByToken(command.refreshToken());

        if (deleted) {
            log.info("로그아웃 성공 - refreshToken 삭제됨");
        } else {
            log.warn("로그아웃 실패 - refreshToken을 찾을 수 없음");
        }
    }

}
