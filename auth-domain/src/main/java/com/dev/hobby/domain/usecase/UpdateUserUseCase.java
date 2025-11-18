package com.dev.hobby.domain.usecase;

import java.time.ZonedDateTime;

public interface UpdateUserUseCase {

    record UpdateUserCommand(
            String userUniqueId,
            String password,
            String role,
            String clientIp
    ) {
    }

    record UpdateUserResult(
            String userUniqueId,
            String email,
            String role,
            ZonedDateTime createDateTime,
            ZonedDateTime editDateTime,
            String ipAddress
    ) {
    }
}