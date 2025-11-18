package com.dev.hobby.domain.usecase;

import java.time.ZonedDateTime;
import java.util.List;

public interface CreateUserUseCase {

    record CreateUserCommand(
            String email,
            String rawPassword,
            String ipAddress
    ) {
    }

    record CreateUserResult(
            String userUniqueId,
            String email,

            String role,
            ZonedDateTime createDateTime,
            ZonedDateTime editDateTime,
            String ipAddress
    ) {
    }
}