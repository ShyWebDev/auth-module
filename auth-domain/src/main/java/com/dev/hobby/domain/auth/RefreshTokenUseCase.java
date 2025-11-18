package com.dev.hobby.domain.auth;

public interface RefreshTokenUseCase {

    RefreshTokenUseCase.RefreshTokenResult refreshToken(RefreshTokenUseCase.RefreshTokenCommand command);

    record RefreshTokenCommand(
            String refreshToken,
            String clientIp
    ) {
    }

    record RefreshTokenResult(
            String userUniqueId,
            String email,
            String role
    ) {
    }

}