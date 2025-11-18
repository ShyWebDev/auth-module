package com.dev.hobby.inbound.auth.rest;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import io.jsonwebtoken.Claims;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.dev.hobby.application.auth.TokenService;
import com.dev.hobby.domain.auth.LogoutUseCase;
import com.dev.hobby.domain.auth.LoginUseCase;
import com.dev.hobby.domain.auth.RefreshTokenUseCase;
import com.dev.hobby.domain.auth.ValidateTokenUseCase;
import com.dev.hobby.domain.exception.GlobalRuntimeException;
import com.dev.hobby.inbound.auth.rest.dto.AuthDto;
import com.dev.hobby.inbound.auth.rest.hateoas.AuthActionLinkBuilder;
import com.dev.hobby.inbound.global.JwtTokenProvider;
import com.dev.hobby.inbound.global.dto.ActionDto;
import com.dev.hobby.inbound.global.dto.ApiResponse;
import com.dev.hobby.inbound.global.util.HttpRequestHelper;
import com.dev.hobby.inbound.global.util.ResponseEntityBuilder;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Auth Management api", description = "인증 관리 API")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final HttpRequestHelper httpRequestHelper;
    private final AuthActionLinkBuilder authActionLinkBuilder;
    private final ResponseEntityBuilder responseBuilder;

    private final JwtTokenProvider jwtTokenProvider;

    private final TokenService tokenService;

    private final LoginUseCase loginUseCase;
    private final RefreshTokenUseCase refreshTokenUseCase;
    // ========================================
    // 로그인
    // ========================================

    /**
     * 사용자 로그인
     * - 이메일/비밀번호 인증
     * - JWT Access Token + Refresh Token 발급
     * - Refresh Token은 HttpOnly 쿠키로 전달 (XSS 방어)
     *
     * @param request            로그인 요청 (email, password)
     * @param httpServletRequest HTTP 요청 (clientIp 추출용)
     * @param httpServletResponse HTTP 응답 (쿠키 설정용)
     * @return 200 OK + LoginResponse (accessToken, tokenType, expiresIn) + HATEOAS 링크
     * @throws GlobalRuntimeException 인증 실패 시
     */
    @Operation(
            summary = "User Login",
            description = """
                    사용자 로그인
                    - 이메일/비밀번호로 인증
                    - JWT Access Token + Refresh Token 발급
                    - Refresh Token은 HttpOnly 쿠키로 전달
                    """
    )
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthDto.LoginResponse>> login(
            @Valid @RequestBody AuthDto.LoginRequest request,
            HttpServletRequest httpServletRequest,
            HttpServletResponse httpServletResponse) {

        log.info("Login attempt - Email: {}", request.email());


        LoginUseCase.LoginCommand command = new LoginUseCase.LoginCommand(
                request.email(),
                request.password(),
                httpRequestHelper.getClientIp(httpServletRequest)
        );
        LoginUseCase.LoginResult result = loginUseCase.login(command);
        String accessToken = jwtTokenProvider.generateAccessToken(
                result.userUniqueId(),
                result.email(),
                result.role());

        String refreshToken = jwtTokenProvider.generateRefreshToken(result.userUniqueId());

        LoginUseCase.SaveRefreshTokenCommand saveRefreshTokenCommand = new LoginUseCase.SaveRefreshTokenCommand(result.userUniqueId(),
                                                                                                                refreshToken,
                                                                                                                httpRequestHelper.getClientIp(httpServletRequest));
        LoginUseCase.SaveRefreshTokenResult saveRefreshTokenResult = loginUseCase.saveRefreshToken(saveRefreshTokenCommand);

        // Refresh Token을 HttpOnly 쿠키로 설정
        setRefreshTokenCookie(httpServletResponse, saveRefreshTokenResult.refreshToken(), saveRefreshTokenResult.refreshExpiresIn());

        // Response 생성 (Access Token만 포함)
        AuthDto.LoginResponse response = new AuthDto.LoginResponse(
                accessToken,
                "Bearer",
                jwtTokenProvider.getAccessTokenValidity() / 1000,
                // refreshToken 응답 body에 포함 안 함!
                null,  // Cookie로 전달되므로
                saveRefreshTokenResult.refreshExpiresIn(),
                result.userUniqueId(),
                result.email(),
                result.role(),null
        );

        // 5. HATEOAS 링크 생성
        List<ActionDto> links = authActionLinkBuilder.buildLoginLinks(result.userUniqueId());

        log.info("Login successful - UserId: {}, Email: {}", result.userUniqueId(), result.email());

        return responseBuilder.ok(response, links);
    }

    // ========================================
    // 로그아웃
    // ========================================

    /**
     * 사용자 로그아웃
     * - Refresh Token 무효화 (DB/Redis)
     * - Refresh Token 쿠키 삭제
     * - Access Token은 클라이언트에서 직접 삭제 필요
     *
     * @param httpServletRequest HTTP 요청 (clientIp, Authorization 헤더)
     * @param httpServletResponse HTTP 응답 (쿠키 삭제용)
     * @return 204 No Content + HATEOAS 링크
     */
    @Operation(
            summary = "User Logout",
            description = """
                    사용자 로그아웃
                    - Refresh Token 무효화
                    - Refresh Token 쿠키 삭제
                    - Access Token은 클라이언트에서 삭제 필요
                    """
    )
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            HttpServletRequest httpServletRequest,
            HttpServletResponse httpServletResponse) {

        log.debug("Logout attempt");

        // 1. Access Token 추출 (Bearer 토큰)
        String accessToken = extractAccessToken(httpServletRequest);

        // 2. Refresh Token 추출 (쿠키)
        String refreshToken = extractRefreshTokenFromCookie(httpServletRequest);

        // 3. Command 생성
        LogoutUseCase.LogoutCommand command = new LogoutUseCase.LogoutCommand(
                accessToken,
                refreshToken,
                httpRequestHelper.getClientIp(httpServletRequest)
        );

        // 4. UseCase 실행 (토큰 무효화)
        tokenService.logout(command);

        // 5. Refresh Token 쿠키 삭제
        deleteRefreshTokenCookie(httpServletResponse);

        // 6. HATEOAS 링크 생성
        List<ActionDto> links = authActionLinkBuilder.buildLogoutLinks();

        log.info("Logout successful");

        return responseBuilder.noContentWithLinks(links);
    }

    // ========================================
    // 토큰 갱신 (Refresh)
    // ========================================

    /**
     * Access Token 갱신
     * - Refresh Token으로 새로운 Access Token 발급
     * - Refresh Token 자동 갱신 (Refresh Token Rotation)
     * - 새 Refresh Token은 HttpOnly 쿠키로 전달
     *
     * @param httpServletRequest HTTP 요청 (clientIp, Refresh Token 쿠키)
     * @param httpServletResponse HTTP 응답 (새 Refresh Token 쿠키)
     * @return 200 OK + RefreshTokenResponse (새 accessToken) + HATEOAS 링크
     * @throws GlobalRuntimeException Refresh Token이 유효하지 않을 때
     */
    @Operation(
            summary = "Refresh Access Token",
            description = """
                    Access Token 갱신
                    - Refresh Token으로 새로운 Access Token 발급
                    - Refresh Token 자동 갱신 (Rotation)
                    - 새 Refresh Token은 HttpOnly 쿠키로 전달
                    """
    )
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthDto.RefreshTokenResponse>> refreshToken(
            HttpServletRequest httpServletRequest,
            HttpServletResponse httpServletResponse) {
        log.debug("Token refresh attempt");

        // 1. Refresh Token 추출 (쿠키)
        String refreshToken = extractRefreshTokenFromCookie(httpServletRequest);

        if (refreshToken == null || refreshToken.isBlank()) {
            log.warn("Refresh token missing in cookie");
            throw new GlobalRuntimeException("auth.refresh.token.missing");
        }

        // 2. Command 생성
        RefreshTokenUseCase.RefreshTokenCommand command = new RefreshTokenUseCase.RefreshTokenCommand(
                refreshToken,
                httpRequestHelper.getClientIp(httpServletRequest)
        );

        // 3. UseCase 실행 (Refresh Token 검증)
        RefreshTokenUseCase.RefreshTokenResult result = refreshTokenUseCase.refreshToken(command);

        // 4. 새 Access Token 생성
        String newAccessToken = jwtTokenProvider.generateAccessToken(
                result.userUniqueId(),
                result.email(),
                result.role());

        // 5. 새 Refresh Token 생성 (Rotation)
        String newRefreshToken = jwtTokenProvider.generateRefreshToken(
                result.userUniqueId());

        // 6. 새 Refresh Token 저장
        LoginUseCase.SaveRefreshTokenCommand saveCommand =
                new LoginUseCase.SaveRefreshTokenCommand(
                        result.userUniqueId(),
                        newRefreshToken,
                        httpRequestHelper.getClientIp(httpServletRequest)
                );

        LoginUseCase.SaveRefreshTokenResult saveResult =
                loginUseCase.saveRefreshToken(saveCommand);

        // 7. 이전 Refresh Token 삭제
        LogoutUseCase.LogoutCommand logoutCommand = new LogoutUseCase.LogoutCommand(
                null,
                refreshToken,
                httpRequestHelper.getClientIp(httpServletRequest)
        );

        tokenService.logoutCurrentDevice(logoutCommand);

        // 8. 새 Refresh Token을 Cookie로 설정
        setRefreshTokenCookie(
                httpServletResponse,
                saveResult.refreshToken(),
                saveResult.refreshExpiresIn()
                             );

        AuthDto.RefreshTokenResponse response =
                new AuthDto.RefreshTokenResponse(
                        newAccessToken,
                        "Bearer",
                        jwtTokenProvider.getAccessTokenValidity() / 1000,
                        null
                );

        List<ActionDto> links = authActionLinkBuilder.buildRefreshTokenLinks();

        log.info("Token refresh successful - userUniqueId: {}", result.userUniqueId());

        return ResponseEntity.ok(ApiResponse.success(response, links));
    }

    // ========================================
    // 토큰 검증
    // ========================================

    /**
     * Access Token 검증
     * - 토큰 유효성 확인
     * - 사용자 정보 반환
     *
     * @param httpServletRequest HTTP 요청 (Authorization 헤더)
     * @return 200 OK + ValidateTokenResponse (사용자 정보) + HATEOAS 링크
     * @throws GlobalRuntimeException 토큰이 유효하지 않을 때
     */
    @Operation(
            summary = "Validate Access Token",
            description = """
                    Access Token 검증
                    - 토큰 유효성 확인
                    - 사용자 정보 반환
                    """
    )
    @GetMapping("/validate")
    public ResponseEntity<ApiResponse<AuthDto.ValidateTokenResponse>> validateToken(
            HttpServletRequest httpServletRequest) {
        log.debug("Token validation attempt");

        // 1. Access Token 추출
        String accessToken = extractAccessToken(httpServletRequest);

        if (accessToken == null || accessToken.isBlank()) {
            log.warn("Access token missing");
            throw new GlobalRuntimeException("auth.access.token.missing");
        }

        try {
            // 2. Controller에서 JWT 검증
            Claims claims = jwtTokenProvider.validateToken(accessToken);

            // 3. Access Token 타입 확인
            String tokenType = claims.get("type", String.class);
            if (!"access".equals(tokenType)) {
                log.warn("Not an access token");
                throw new GlobalRuntimeException("auth.token.invalid.type");
            }

            // 4. 토큰에서 정보 추출
            String userUniqueId = claims.getSubject();
            String email = claims.get("email", String.class);
            String role = claims.get("role", String.class);

            // ✅ 만료 시간 추출
            ZonedDateTime expiresDatetime = ZonedDateTime.ofInstant(
                    claims.getExpiration().toInstant(),
                    ZoneId.from().systemDefault()
                                                                   );

            // 5. Service에는 userUniqueId만 전달하여 사용자 상태 확인
            ValidateTokenUseCase.ValidateTokenCommand command =
                    new ValidateTokenUseCase.ValidateTokenCommand(
                            userUniqueId,
                            httpRequestHelper.getClientIp(httpServletRequest)
                    );

            ValidateTokenUseCase.ValidateTokenResult result =
                    loginUseCase.validateToken(command);

            if (!result.valid()) {
                log.warn("User validation failed - userUniqueId: {}, reason: {}",
                         userUniqueId, result.reason());
                throw new GlobalRuntimeException("auth.user.invalid");
            }

            // 6. ✅ Action Links 생성
            List<ActionDto> links = authActionLinkBuilder.buildValidateTokenLinks();

            // 7. 응답
            AuthDto.ValidateTokenResponse response = new AuthDto.ValidateTokenResponse(
                    true,
                    userUniqueId,
                    email,
                    role,
                    expiresDatetime,
                    links  // ✅ links 추가
            );

            log.info("Token validation successful - userUniqueId: {}", userUniqueId);

            return ResponseEntity.ok(ApiResponse.success(response));

        } catch (JwtException e) {
            log.warn("JWT validation failed: {}", e.getMessage());

            // ✅ 실패 응답
            AuthDto.ValidateTokenResponse response = new AuthDto.ValidateTokenResponse(
                    false,
                    null,
                    null,
                    null,
                    null,
                    null
            );

            // ✅ return 추가
            return ResponseEntity.ok(ApiResponse.success(response));
        }
    }

    /**
     * Refresh Token을 HttpOnly 쿠키로 설정
     * - XSS 공격 방어 (JavaScript 접근 불가)
     * - Secure 플래그 설정 (HTTPS Only)
     * - SameSite=Strict (CSRF 방어)
     *
     * @param response HTTP 응답
     * @param refreshToken Refresh Token
     * @param maxAgeSeconds 쿠키 유효기간 (초)
     */
    private void setRefreshTokenCookie(HttpServletResponse response, String refreshToken, long maxAgeSeconds) {
        jakarta.servlet.http.Cookie cookie = new jakarta.servlet.http.Cookie("refreshToken", refreshToken);
        cookie.setHttpOnly(true);  // JavaScript 접근 불가
        cookie.setSecure(true);    // HTTPS Only
        cookie.setPath("/api/auth");  // 경로 제한
        cookie.setMaxAge((int) maxAgeSeconds);
        cookie.setAttribute("SameSite", "Strict");  // CSRF 방어

        response.addCookie(cookie);

        log.debug("Refresh token cookie set - MaxAge: {}s", maxAgeSeconds);
    }

    /**
     * Cookie에서 Refresh Token 추출
     */
    private String extractRefreshTokenFromCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if ("refreshToken".equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }
        return null;
    }

    /**
     * Refresh Token 쿠키 삭제
     *
     * @param response HTTP 응답
     */
    private void deleteRefreshTokenCookie(HttpServletResponse response) {
        jakarta.servlet.http.Cookie cookie = new jakarta.servlet.http.Cookie("refreshToken", null);
        cookie.setHttpOnly(true);
        cookie.setSecure(true);
        cookie.setPath("/api/auth");
        cookie.setMaxAge(0);  // 즉시 만료

        response.addCookie(cookie);

        log.debug("Refresh token cookie deleted");
    }

    /**
     * Authorization 헤더에서 Access Token 추출
     * - "Bearer {token}" 형식에서 토큰만 추출
     *
     * @param request HTTP 요청
     * @return Access Token (없으면 null)
     */
    private String extractAccessToken(HttpServletRequest request) {
        String bearerToken = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }

        return null;
    }
}
