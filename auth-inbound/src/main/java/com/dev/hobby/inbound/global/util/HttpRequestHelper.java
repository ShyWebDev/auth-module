package com.dev.hobby.inbound.global.util;

import java.util.regex.Pattern;

import jakarta.annotation.Nullable;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;

/**
 * HTTP 요청 정보 추출 유틸리티
 * <p>
 * HTTP 요청으로부터 클라이언트 IP, User-Agent 등의 정보를 추출합니다.
 * 프록시 환경(로드 밸런서, CDN 등)을 고려하여 실제 클라이언트 정보를 파악합니다.
 * </p>
 */
@Component
@Slf4j
public class HttpRequestHelper {
    /**
    * HTTP 헤더명
    */
    private static final class Headers {
        static final String X_FORWARDED_FOR = "X-Forwarded-For";
        static final String PROXY_CLIENT_IP = "Proxy-Client-IP";
        static final String WL_PROXY_CLIENT_IP = "WL-Proxy-Client-IP";
        static final String HTTP_X_FORWARDED_FOR = "HTTP_X_FORWARDED_FOR";
        static final String HTTP_CLIENT_IP = "HTTP_CLIENT_IP";
        static final String HTTP_FORWARDED_FOR = "HTTP_FORWARDED_FOR";
        static final String HTTP_FORWARDED = "HTTP_FORWARDED";
        static final String REMOTE_ADDR = "REMOTE_ADDR";
        static final String USER_AGENT = "User-Agent";
        static final String X_REAL_IP = "X-Real-IP";  // Nginx
        static final String CF_CONNECTING_IP = "CF-Connecting-IP";  // CloudFlare

        private Headers() {
            throw new UnsupportedOperationException("Utility class");
        }
    }
    /**
     * 클라이언트 IP 추출 시 확인할 헤더 목록 (우선순위 순서)
     * <p>
     * 프록시 환경에서 실제 클라이언트 IP를 찾기 위해
     * 여러 헤더를 순서대로 확인합니다.
     * </p>
     */
    private static final String[] IP_HEADER_CANDIDATES = {
            Headers.X_FORWARDED_FOR,        // 표준 프록시 헤더 (우선순위 1)
            Headers.CF_CONNECTING_IP,       // CloudFlare
            Headers.X_REAL_IP,              // Nginx
            Headers.PROXY_CLIENT_IP,        // Apache
            Headers.WL_PROXY_CLIENT_IP,     // WebLogic
            Headers.HTTP_X_FORWARDED_FOR,   // 비표준 변형
            Headers.HTTP_CLIENT_IP,         // 비표준 변형
            Headers.HTTP_FORWARDED_FOR,     // 비표준 변형
            Headers.HTTP_FORWARDED,         // 비표준 변형
            Headers.REMOTE_ADDR             // 직접 연결 (폴백)
    };

    /**
     * 무효한 IP 주소 값
     */
    private static final String[] INVALID_IP_VALUES = {
            "unknown",
            "127.0.0.1",        // localhost (프록시 자체 IP일 가능성)
            "0:0:0:0:0:0:0:1",  // localhost IPv6
            "::1"               // localhost IPv6 축약형
    };

    /**
     * IPv4 주소 패턴
     */
    private static final Pattern IPV4_PATTERN = Pattern.compile(
            "^((25[0-5]|(2[0-4]|1\\d|[1-9]|)\\d)\\.?\\b){4}$"
                                                               );

    /**
     * IPv6 주소 패턴 (간단한 검증)
     */
    private static final Pattern IPV6_PATTERN = Pattern.compile(
            "^([0-9a-fA-F]{1,4}:){7}[0-9a-fA-F]{1,4}$|" +  // 전체 형식
            "^::([0-9a-fA-F]{1,4}:){0,6}[0-9a-fA-F]{1,4}$|" +  // :: 시작
            "^([0-9a-fA-F]{1,4}:){1,7}:$"  // :: 포함
                                                               );

    /**
     * 알 수 없는 IP (폴백)
     */
    private static final String UNKNOWN_IP = "unknown";

    // ============================================================
    // Public Methods
    // ============================================================

    /**
     * 클라이언트의 실제 IP 주소 추출
     * <p>
     * 프록시 환경을 고려하여 다음 순서로 IP를 추출합니다:
     * </p>
     *
     * @param request HTTP 요청 객체
     * @return 클라이언트 IP 주소 (추출 실패 시 "unknown")
     */
    public String getClientIp(HttpServletRequest request) {
        // 각 헤더를 순서대로 확인
        for (String header : IP_HEADER_CANDIDATES) {
            String ip = extractIpFromHeader(request, header);
            if (ip != null) {
                log.debug("Client IP extracted from header '{}': {}", header, ip);
                return ip;
            }
        }

        // 모든 헤더에서 실패 시 RemoteAddr 사용
        String remoteAddr = request.getRemoteAddr();
        if (isValidIp(remoteAddr)) {
            log.debug("Client IP from RemoteAddr: {}", remoteAddr);
            return remoteAddr;
        }

        // 최종 폴백
        log.warn("Failed to extract valid client IP, returning 'unknown'");
        return UNKNOWN_IP;
    }

    /**
     * User-Agent 헤더 추출
     * <p>
     * 클라이언트의 브라우저/디바이스 정보를 나타내는 User-Agent를 반환합니다.
     * </p>
     *
     * @param request HTTP 요청 객체
     * @return User-Agent 문자열 (없으면 null)
     */
    @Nullable
    public String getUserAgent(HttpServletRequest request) {
        String userAgent = request.getHeader(Headers.USER_AGENT);

        if (log.isDebugEnabled() && userAgent != null) {
            log.debug("User-Agent: {}",
                      userAgent.length() > 100 ? userAgent.substring(0, 100) + "..." : userAgent);
        }

        return userAgent;
    }

    /**
     * 요청이 모바일 기기에서 왔는지 확인
     * <p>
     * User-Agent를 분석하여 모바일 기기 여부를 판단합니다.
     * </p>
     *
     * @param request HTTP 요청 객체
     * @return 모바일 기기면 true
     */
    public boolean isMobileDevice(HttpServletRequest request) {
        String userAgent = getUserAgent(request);
        if (userAgent == null) {
            return false;
        }

        String lowerUserAgent = userAgent.toLowerCase();
        return lowerUserAgent.contains("mobile") ||
               lowerUserAgent.contains("android") ||
               lowerUserAgent.contains("iphone") ||
               lowerUserAgent.contains("ipad") ||
               lowerUserAgent.contains("ipod");
    }

    /**
     * 특정 헤더에서 유효한 IP 추출
     *
     * @param request HTTP 요청
     * @param header  헤더명
     * @return 유효한 IP 주소 또는 null
     */
    @Nullable
    private String extractIpFromHeader(HttpServletRequest request, String header) {
        String value = request.getHeader(header);

        if (value == null || value.isEmpty()) {
            return null;
        }

        // X-Forwarded-For 형식: "client, proxy1, proxy2"
        // 첫 번째 IP가 실제 클라이언트
        String ip = value.split(",")[0].trim();

        // 유효성 검증
        if (isValidIp(ip)) {
            return ip;
        }

        return null;
    }

    /**
     * IP 주소 유효성 검증
     * <p>
     * 다음을 확인합니다:
     * </p>
     *
     * @param ip 검증할 IP 주소
     * @return 유효하면 true
     */
    private boolean isValidIp(@Nullable String ip) {
        if (ip == null || ip.isEmpty()) {
            return false;
        }

        // 무효한 값 확인
        for (String invalid : INVALID_IP_VALUES) {
            if (invalid.equalsIgnoreCase(ip)) {
                return false;
            }
        }

        // IPv4 또는 IPv6 형식 확인
        return IPV4_PATTERN.matcher(ip).matches() ||
               IPV6_PATTERN.matcher(ip).matches();
    }

    /**
     * IPv4 주소 여부 확인
     *
     * @param ip IP 주소
     * @return IPv4면 true
     */
    public boolean isIPv4(@Nullable String ip) {
        return ip != null && IPV4_PATTERN.matcher(ip).matches();
    }

    /**
     * IPv6 주소 여부 확인
     *
     * @param ip IP 주소
     * @return IPv6면 true
     */
    public boolean isIPv6(@Nullable String ip) {
        return ip != null && IPV6_PATTERN.matcher(ip).matches();
    }
}
