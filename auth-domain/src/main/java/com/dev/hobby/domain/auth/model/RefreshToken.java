package com.dev.hobby.domain.auth.model;

import java.time.ZonedDateTime;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
public class RefreshToken {
    String token;
    String userUniqueId;
    ZonedDateTime expiresDatetime;
    String tokenType;
    String clientIp;
    ZonedDateTime createDatetime;
}
