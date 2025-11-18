package com.dev.hobby.domain.usecase;

import java.time.ZonedDateTime;

public interface CreateSearchesUserCursorUseCase {

    record CreateSearchesUserCursorCommand(
            String role,
            ZonedDateTime lastLoginDateTime,
            String clientIp
    ) {
    }

    record CreateSearchesUserCursorResult(
            String queryId,
            ZonedDateTime createDateTime,
            ZonedDateTime expiresDateTime
    ) {
    }
}