package com.dev.hobby.domain.usecase;

import java.time.ZonedDateTime;
import java.util.List;

public interface GetUserUseCase {

    record GetUserCommand(
            String userUniqueId,
            String clientIp
    ) {
    }

    record GetUserResult(
            String userUniqueId,
            String email,
            String role,
            ZonedDateTime createDateTime,
            ZonedDateTime editDateTime,
            String ipAddress
    ) {
    }
}