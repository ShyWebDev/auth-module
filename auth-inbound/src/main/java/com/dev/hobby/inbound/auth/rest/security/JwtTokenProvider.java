package com.dev.hobby.inbound.auth.rest.security;


import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import javax.crypto.SecretKey;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;

/**
 * JWT 토큰 생성 및 검증 Provider
 * - Access Token 생성/검증
 * - 토큰 정보 추출 (userId, email, role)
 * - 만료 시간 확인
 *
 * JWT 구조:
 * - Header: 알고리즘, 토큰 타입
 * - Payload: 사용자 정보 (Claims)
 * - Signature: 서명
 */

@Component
@Slf4j
public class JwtTokenProvider {
    private final SecretKey secretKey;
    private final long accessTokenValidityInMilliseconds;
    private final String issuer;
    private final ZoneId serverZoneId;  // 서버 타임존

    public JwtTokenProvider(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.access-token-validity-in-seconds:3600}") long accessTokenValidity,
            @Value("${jwt.issuer:hobby-app}") String issuer,
            @Value("${app.timezone:Asia/Seoul}") String timezone) {

        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTokenValidityInMilliseconds = accessTokenValidity * 1000;
        this.issuer = issuer;
        this.serverZoneId = ZoneId.of(timezone);

        log.info("JwtTokenProvider initialized - Validity: {}s, Issuer: {}, Timezone: {}",
                 accessTokenValidity, issuer, timezone);
    }

    /**
     * Access Token 생성
     *
     * @param userUniqueId 사용자 고유 ID
     * @param email 이메일
     * @param role 역할
     * @return JWT Access Token
     */
    public String generateAccessToken(String userUniqueId, String email, String role) {
        log.debug("Generating access token - UserId: {}, Email: {}", userUniqueId, email);

        ZonedDateTime now = ZonedDateTime.now(serverZoneId);
        ZonedDateTime validity = now.plusSeconds(accessTokenValidityInMilliseconds / 1000);

        // ZonedDateTime → Date 변환 (JWT는 Date 사용)
        Date issuedAt = Date.from(now.toInstant());
        Date expiresAt = Date.from(validity.toInstant());

        // Claims 구성
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userUniqueId);
        claims.put("email", email);
        claims.put("role", role);
        claims.put("type", "access");
        claims.put("timezone", serverZoneId.getId());  // 타임존 정보 포함
        claims.put("iat", now.toEpochSecond());

        String token = Jwts.builder()
                .setClaims(claims)
                .setSubject(userUniqueId)
                .setIssuer(issuer)
                .setIssuedAt(issuedAt)
                .setExpiration(expiresAt)
                .signWith(secretKey, SignatureAlgorithm.HS256)
                .compact();

        log.debug("Access token generated - UserId: {}, ExpiresAt: {} ({})",
                  userUniqueId, validity, serverZoneId.getId());

        return token;
    }

    /**
     * 토큰 유효성 검증
     */
    public boolean validateToken(String token) {
        try {
            Jwts.parserBuilder()
                    .setSigningKey(secretKey)
                    .build()
                    .parseClaimsJws(token);

            log.debug("Token validation successful");
            return true;

        } catch (SignatureException e) {
            log.error("Invalid JWT signature: {}", e.getMessage());
        } catch (MalformedJwtException e) {
            log.error("Invalid JWT token: {}", e.getMessage());
        } catch (ExpiredJwtException e) {
            log.error("Expired JWT token: {}", e.getMessage());
        } catch (UnsupportedJwtException e) {
            log.error("Unsupported JWT token: {}", e.getMessage());
        } catch (IllegalArgumentException e) {
            log.error("JWT claims string is empty: {}", e.getMessage());
        } catch (Exception e) {
            log.error("JWT validation error: {}", e.getMessage());
        }

        return false;
    }

    /**
     * 토큰에서 사용자 ID 추출
     */
    public String getUserIdFromToken(String token) {
        Claims claims = parseClaims(token);
        return claims.get("userId", String.class);
    }

    /**
     * 토큰에서 이메일 추출
     */
    public String getEmailFromToken(String token) {
        Claims claims = parseClaims(token);
        return claims.get("email", String.class);
    }

    /**
     * 토큰에서 역할 추출
     */
    public String getRoleFromToken(String token) {
        Claims claims = parseClaims(token);
        return claims.get("role", String.class);
    }

    /**
     * 토큰 만료 시간 추출 (ZonedDateTime)
     *
     * @param token JWT 토큰
     * @return 만료 시간 (서버 타임존)
     */
    public ZonedDateTime getExpirationFromToken(String token) {
        Claims claims = parseClaims(token);
        Date expiration = claims.getExpiration();

        // Date → ZonedDateTime 변환
        return ZonedDateTime.ofInstant(
                expiration.toInstant(),
                serverZoneId
                                      );
    }

    /**
     * 토큰 만료 시간 추출 (특정 타임존)
     *
     * @param token JWT 토큰
     * @param zoneId 원하는 타임존
     * @return 만료 시간 (지정된 타임존)
     */
    public ZonedDateTime getExpirationFromToken(String token, ZoneId zoneId) {
        Claims claims = parseClaims(token);
        Date expiration = claims.getExpiration();

        return ZonedDateTime.ofInstant(
                expiration.toInstant(),
                zoneId
                                      );
    }

    /**
     * 토큰 발행 시간 추출 (ZonedDateTime)
     */
    public ZonedDateTime getIssuedAtFromToken(String token) {
        Claims claims = parseClaims(token);
        Date issuedAt = claims.getIssuedAt();

        return ZonedDateTime.ofInstant(
                issuedAt.toInstant(),
                serverZoneId
                                      );
    }

    /**
     * 토큰의 타임존 정보 추출
     */
    public String getTimezoneFromToken(String token) {
        Claims claims = parseClaims(token);
        return claims.get("timezone", String.class);
    }

    /**
     * 토큰 남은 유효 시간 (초)
     */
    public long getRemainingTime(String token) {
        try {
            ZonedDateTime expiration = getExpirationFromToken(token);
            ZonedDateTime now = ZonedDateTime.now(serverZoneId);

            long remaining = expiration.toEpochSecond() - now.toEpochSecond();
            return Math.max(0, remaining);
        } catch (ExpiredJwtException e) {
            return 0;
        }
    }

    /**
     * 토큰 만료까지 남은 시간 (사람이 읽을 수 있는 형식)
     */
    public String getRemainingTimeHumanReadable(String token) {
        long seconds = getRemainingTime(token);

        if (seconds <= 0) {
            return "만료됨";
        }

        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs = seconds % 60;

        if (hours > 0) {
            return String.format("%d시간 %d분 %d초", hours, minutes, secs);
        } else if (minutes > 0) {
            return String.format("%d분 %d초", minutes, secs);
        } else {
            return String.format("%d초", secs);
        }
    }

    // ========================================
    // Private: Claims 파싱
    // ========================================

    private Claims parseClaims(String token) {
        try {
            return Jwts.parserBuilder()
                    .setSigningKey(secretKey)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
        } catch (ExpiredJwtException e) {
            log.debug("Token expired, but extracting claims");
            return e.getClaims();
        }
    }

    // ========================================
    // Utility
    // ========================================

    /**
     * 토큰 디버그 정보 출력 (ZonedDateTime 버전)
     */
    public String getDebugInfo(String token) {
        try {
            Claims claims = parseClaims(token);
            ZonedDateTime issuedAt = getIssuedAtFromToken(token);
            ZonedDateTime expiration = getExpirationFromToken(token);

            return String.format(
                    "Token Debug Info:\n" +
                    "  Subject: %s\n" +
                    "  Issuer: %s\n" +
                    "  Issued At: %s (%s)\n" +
                    "  Expiration: %s (%s)\n" +
                    "  Type: %s\n" +
                    "  UserId: %s\n" +
                    "  Email: %s\n" +
                    "  Role: %s\n" +
                    "  Timezone: %s\n" +
                    "  Remaining: %s",
                    claims.getSubject(),
                    claims.getIssuer(),
                    issuedAt.toString(), issuedAt.getZone().getId(),
                    expiration.toString(), expiration.getZone().getId(),
                    claims.get("type"),
                    claims.get("userId"),
                    claims.get("email"),
                    claims.get("role"),
                    claims.get("timezone"),
                    getRemainingTimeHumanReadable(token)
                                );
        } catch (Exception e) {
            return "Invalid token: " + e.getMessage();
        }
    }

    /**
     * 현재 서버 시간 (ZonedDateTime)
     */
    public ZonedDateTime getCurrentServerTime() {
        return ZonedDateTime.now(serverZoneId);
    }

    /**
     * Instant → ZonedDateTime 변환 (서버 타임존)
     */
    public ZonedDateTime toZonedDateTime(Instant instant) {
        return ZonedDateTime.ofInstant(instant, serverZoneId);
    }

    /**
     * Date → ZonedDateTime 변환 (서버 타임존)
     */
    public ZonedDateTime toZonedDateTime(Date date) {
        return ZonedDateTime.ofInstant(date.toInstant(), serverZoneId);
    }
}
