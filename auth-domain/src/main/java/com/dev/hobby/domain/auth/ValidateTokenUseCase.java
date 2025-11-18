package com.dev.hobby.domain.auth;


public interface ValidateTokenUseCase {

    ValidateTokenResult validateToken(ValidateTokenCommand command);

    record ValidateTokenCommand(
            String accessToken,
            String clientIp
    ) {}

    record ValidateTokenResult(
            boolean valid,
            String reason
    ) {}
}
