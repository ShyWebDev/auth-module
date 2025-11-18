package com.dev.hobby.domain.usecase;

import java.time.ZonedDateTime;

public interface CreateUserBatchUseCase {

    record CreateUsersCommand(
            String email,
            String rawPassword,
            String ipAddress
    ) {
    }

    record CreateUsersResult(
            String userUniqueId,
            String email,

            String role,
            ZonedDateTime createDateTime,
            ZonedDateTime editDateTime,
            String ipAddress
    ) {
    }
}