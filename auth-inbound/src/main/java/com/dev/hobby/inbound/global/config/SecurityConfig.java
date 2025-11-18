package com.dev.hobby.inbound.global.config;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Spring Security 설정
 * <p>
 * REST API 를 위한 Stateless 인증 구성:
 * <ul>
 *   <li>JWT 기반 인증 (세션 미사용)</li>
 *   <li>CSRF 비활성화</li>
 *   <li>CORS 설정</li>
 *   <li>엔드포인트별 인증/인가 규칙</li>
 * </ul>
 * </p>
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // CSRF 비활성화 (REST API - Stateless)
                .csrf(AbstractHttpConfigurer::disable)

                // CORS 설정
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))

                // 세션 정책: Stateless (JWT 사용)
                .sessionManagement(session -> session
                                           .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                                  )

                // 엔드포인트별 인증/인가 설정
                .authorizeHttpRequests(auth -> auth
                                               // === 1. Swagger/OpenAPI (완전 공개) ===
                                               .requestMatchers(
                                                       "/swagger-ui/**",
                                                       "/swagger-ui.html",
                                                       "/v3/api-docs/**",
                                                       "/api-docs/**",
                                                       "/swagger-resources/**",
                                                       "/webjars/**"
                                                               ).permitAll()

                                               // === 2. Health Check (완전 공개) ===
                                               .requestMatchers(
                                                       "/actuator/health",
                                                       "/actuator/info"
                                                               ).permitAll()

                                               // === 3. 인증 관련 (완전 공개) ===
                                               .requestMatchers(
                                                       "/api/auth/login",        // 로그인
                                                       "/api/auth/refresh",      // 토큰 갱신
                                                       "/api/auth/logout"        // 로그아웃
                                                               ).permitAll()

                                               // === 4. 회원가입 (완전 공개) ===
                                               .requestMatchers(HttpMethod.POST, "/api/users/register").permitAll()
                                               // === 6. 나머지 모든 요청 - 인증 필요 ===
                                               .anyRequest().permitAll() // TODO: authenticated()로 변경 (JWT 필터 추가 후)
                                      )

                // HTTP Basic 비활성화 (JWT 사용)
                .httpBasic(AbstractHttpConfigurer::disable)

                // Form Login 비활성화 (REST API)
                .formLogin(AbstractHttpConfigurer::disable)
                /*
                // 보안 헤더 설정 // TODO: 보안 헤더 설정
                .headers(headers -> headers
                                  // X-Frame-Options: DENY - iframe 삽입 차단 (클릭재킹 공격 방지)
                                .frameOptions(frame -> frame.deny())

                                // X-Content-Type-Options: nosniff - MIME 타입 스니핑 방지
                                .contentTypeOptions(contentType -> contentType.disable())

                                // X-XSS-Protection: 비활성화 (최신 브라우저는 CSP 사용 권장)
                                .xssProtection(xss -> xss.disable())

                                // Strict-Transport-Security: HTTPS 강제 (1년, 서브도메인 포함)
                                .httpStrictTransportSecurity(hsts -> hsts
                                        .includeSubDomains(true)      // 모든 서브도메인에 적용
                                        .maxAgeInSeconds(31536000)    // 1년 (365일)
                                )
                        )

                // 인증/인가 예외 처리 // TODO: 인증/인가 예외 처리
                .exceptionHandling(exception -> exception
                                           // 인증 실패 시 처리 (401 Unauthorized)
                                           // 예: JWT 토큰 없음, 만료됨, 유효하지 않음
                                           .authenticationEntryPoint((request, response, authException) -> {
                                               response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                                               response.setCharacterEncoding("UTF-8");
                                               response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                                               response.getWriter().write(
                                                       "{\"error\":\"Unauthorized\",\"message\":\"인증이 필요합니다.\"}"
                                                                         );
                                           })
                                           // 인가 실패 시 처리 (403 Forbidden)
                                           // 예: 인증은 되었으나 권한(Role)이 부족함
                                           .accessDeniedHandler((request, response, accessDeniedException) -> {
                                               response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                                               response.setCharacterEncoding("UTF-8");
                                               response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                                               response.getWriter().write(
                                                       "{\"error\":\"Forbidden\",\"message\":\"접근 권한이 없습니다.\"}"
                                                                         );
                                           })
                                  )*/;
        return http.build();
    }

    /**
     * CORS 설정
     * <p>
     * Cross-Origin Resource Sharing 정책 정의:
     * <ul>
     *   <li>허용 Origin: 개발/운영 환경 분리</li>
     *   <li>허용 메서드: GET, POST, PATCH, DELETE, OPTIONS</li>
     *   <li>인증 정보 포함 허용</li>
     *   <li>Preflight 캐시: 1시간</li>
     * </ul>
     * </p>
     *
     * @return CORS 설정 소스
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        // 허용할 Origin (환경별 분리 권장)
        // TODO: 운영 환경에서는 실제 프론트엔드 도메인으로 변경
        configuration.setAllowedOrigins(List.of(
                "http://localhost:8080"      // 백엔드 (개발)
                                               ));

        // 허용할 HTTP 메서드
        configuration.setAllowedMethods(List.of(
                HttpMethod.GET.name(),
                HttpMethod.POST.name(),
                HttpMethod.PATCH.name(),
                HttpMethod.DELETE.name(),
                HttpMethod.OPTIONS.name()));

        // 허용할 헤더
        configuration.setAllowedHeaders(List.of(
                "Authorization",                    // JWT 토큰 등 인증 정보
                "Content-Type",                     // 요청 본문의 미디어 타입(application/json 등)
                "X-Requested-With",                 // AJAX 요청 식별용(XMLHttpRequest)
                "Accept",                           // 클라이언트가 수용 가능한 응답 미디어 타입
                "Origin",                           // 요청의 출처 도메인(CORS 검증용)
                "Access-Control-Request-Method",    // Preflight 요청 시 실제 사용할 HTTP 메서드
                "Access-Control-Request-Headers"    // Preflight 요청 시 실제 사용할 HTTP 메서드
                                               ));

        // 노출할 헤더 (클라이언트에서 접근 가능)
        configuration.setExposedHeaders(List.of(
                "Authorization",        // 갱신된 JWT 토큰 등 인증 정보 (토큰 자동 갱신 시 사용)
                "Content-Disposition"   // 파일 다운로드 시 파일명 정보
                                               ));

        // 인증 정보 포함 허용 (쿠키, Authorization 헤더)
        configuration.setAllowCredentials(true);

        // Preflight 요청 캐시 시간 (1시간)
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);

        return source;
    }

}
