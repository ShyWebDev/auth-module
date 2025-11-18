package com.dev.hobby.domain.auth;

public interface LogoutUseCase {

    void logout(LogoutUseCase.LogoutCommand command);
    void logoutCurrentDevice(LogoutUseCase.LogoutCommand command);

    record LogoutCommand(
            String accessToken,
            String refreshToken,
            String clientIp
    ) {
    }

}