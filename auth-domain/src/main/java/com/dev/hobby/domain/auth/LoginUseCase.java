package com.dev.hobby.domain.auth;

import java.time.ZoneId;
import java.time.ZonedDateTime;

import com.dev.hobby.domain.usecase.GetSearchUserCursorUseCase;

public interface LoginUseCase {

    LoginResult login(LoginCommand command);
    SaveRefreshTokenResult saveRefreshToken(SaveRefreshTokenCommand command);

    record LoginCommand(
            String email,
            String password,
            String clientIp
    ) {
    }

    record LoginResult(
            String userUniqueId,
            String email,
            String role
    ) {
    }

    record SaveRefreshTokenCommand(
            String userUniqueId,
            String refreshToken,
            String clientIp
    ) {
    }

    record SaveRefreshTokenResult(
            String refreshToken,
            ZonedDateTime expiresDatetime,
            long refreshExpiresIn
    ) {
    }

}