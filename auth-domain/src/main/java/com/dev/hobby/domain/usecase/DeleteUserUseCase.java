package com.dev.hobby.domain.usecase;

public interface DeleteUserUseCase {

    record DeleteUserCommand(
            String userUniqueId,
            String clientIp
    ) {
    }

    record DeleteUserResult(
            String userUniqueId
    ) {
    }
}