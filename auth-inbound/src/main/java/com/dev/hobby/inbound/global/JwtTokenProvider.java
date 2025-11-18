package com.dev.hobby.inbound.global;


import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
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
import lombok.Getter;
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

    @Value("${jwt.access-token-validity}")
    @Getter
    private long accessTokenValidity; // 밀리초

    @Value("${jwt.refresh-token-validity}")
    @Getter
    private long refreshTokenValidity; // 밀리초

    /**
     * Access Token 생성
     *
     * @param userId 사용자 ID
     * @param email 이메일
     * @param role 권한 (USER, ADMIN 등)
     * @return JWT Access Token
     */
    public String generateAccessToken(String userUniqueId, String email, String role) {
        Date now = new Date();
        Date validity = new Date(now.getTime() + accessTokenValidity);

        return Jwts.builder()
                .setSubject(userUniqueId)                    // subject: userId
                .claim("email", email)                            // custom claim
                .claim("role", role)                              // custom claim
                .claim("type", "access")                          // 토큰 타입
                .setIssuedAt(now)                                 // 발급 시간
                .setExpiration(validity)                          // 만료 시간
                .signWith(secretKey, SignatureAlgorithm.HS256)    // 서명
                .compact();
    }

    /**
     * Refresh Token 생성
     *
     * @param userId 사용자 ID
     * @return JWT Refresh Token
     */
    public String generateRefreshToken(String userUniqueId) {
        Date now = new Date();
        Date validity = new Date(now.getTime() + refreshTokenValidity);

        return Jwts.builder()
                .setSubject(userUniqueId)
                .claim("type", "refresh")                         // 토큰 타입
                .setIssuedAt(now)
                .setExpiration(validity)
                .signWith(secretKey, SignatureAlgorithm.HS256)
                .compact();
    }

    /**
     * 토큰 검증 및 Claims 추출
     *
     * @param token JWT 토큰
     * @return Claims
     * @throws JwtException 토큰이 유효하지 않을 경우
     */
    public Claims validateToken(String token) {
        try {
            return Jwts.parserBuilder()
                    .setSigningKey(secretKey)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
        } catch (ExpiredJwtException e) {
            log.warn("만료된 토큰: {}", e.getMessage());
            throw new JwtException("만료된 토큰입니다", e);
        } catch (UnsupportedJwtException e) {
            log.warn("지원하지 않는 토큰: {}", e.getMessage());
            throw new JwtException("지원하지 않는 토큰입니다", e);
        } catch (MalformedJwtException e) {
            log.warn("잘못된 형식의 토큰: {}", e.getMessage());
            throw new JwtException("잘못된 형식의 토큰입니다", e);
        } catch (SecurityException | SignatureException e) {
            log.warn("서명 검증 실패: {}", e.getMessage());
            throw new JwtException("서명이 유효하지 않은 토큰입니다", e);
        } catch (IllegalArgumentException e) {
            log.warn("빈 토큰: {}", e.getMessage());
            throw new JwtException("토큰이 비어있습니다", e);
        }
    }

    /**
     * 토큰에서 userId 추출
     *
     * @param token JWT 토큰
     * @return userId
     */
    public Long extractUserId(String token) {
        Claims claims = validateToken(token);
        return Long.parseLong(claims.getSubject());
    }

    /**
     * 토큰에서 email 추출
     *
     * @param token JWT 토큰
     * @return email
     */
    public String extractEmail(String token) {
        Claims claims = validateToken(token);
        return claims.get("email", String.class);
    }

    /**
     * 토큰에서 role 추출
     *
     * @param token JWT 토큰
     * @return role
     */
    public String extractRole(String token) {
        Claims claims = validateToken(token);
        return claims.get("role", String.class);
    }

    /**
     * Access Token인지 확인
     *
     * @param token JWT 토큰
     * @return Access Token 여부
     */
    public boolean isAccessToken(String token) {
        Claims claims = validateToken(token);
        String type = claims.get("type", String.class);
        return "access".equals(type);
    }

    /**
     * Refresh Token인지 확인
     *
     * @param token JWT 토큰
     * @return Refresh Token 여부
     */
    public boolean isRefreshToken(String token) {
        Claims claims = validateToken(token);
        String type = claims.get("type", String.class);
        return "refresh".equals(type);
    }

    /**
     * 토큰 만료 시간 추출 (LocalDateTime)
     *
     * @param token JWT 토큰
     * @return 만료 시간
     */
    public LocalDateTime extractExpiration(String token) {
        Claims claims = validateToken(token);
        Date expiration = claims.getExpiration();
        return expiration.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime();
    }

    /**
     * 토큰 발급 시간 추출 (LocalDateTime)
     *
     * @param token JWT 토큰
     * @return 발급 시간
     */
    public LocalDateTime extractIssuedAt(String token) {
        Claims claims = validateToken(token);
        Date issuedAt = claims.getIssuedAt();
        return issuedAt.toInstant()
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime();
    }

    /**
     * 토큰 만료 여부 확인 (예외 발생 없이)
     *
     * @param token JWT 토큰
     * @return 만료 여부
     */
    public boolean isTokenExpired(String token) {
        try {
            Claims claims = validateToken(token);
            return claims.getExpiration().before(new Date());
        } catch (JwtException e) {
            return true; // 검증 실패 = 만료된 것으로 간주
        }
    }

    /**
     * 토큰 유효성 검증 (예외 발생 없이)
     *
     * @param token JWT 토큰
     * @return 유효 여부
     */
    public boolean isValidToken(String token) {
        try {
            validateToken(token);
            return true;
        } catch (JwtException e) {
            return false;
        }
    }

    /**
     * Bearer 토큰에서 실제 토큰 추출
     *
     * @param bearerToken "Bearer {token}" 형식
     * @return 순수 토큰 문자열
     */
    public String extractTokenFromBearer(String bearerToken) {
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return bearerToken;
    }
}
