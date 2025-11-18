package com.dev.hobby.inbound.global.config;

import java.io.IOException;
import java.time.Instant;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;

/**
 * HTTP 요청의 시작 시간을 기록하고 관리하는 필터.
 * <p>
 * ThreadLocal 을 사용하여 요청별 시작 시간을 저장하며,
 * {@link ApiResponseAdvice}에서 응답 시간 계산에 사용됩니다.
 * </p>
 *
 * <p><strong>주의:</strong> 반드시 필터 체인의 최상위에서 실행되어야 정확한 시간 측정이 가능합니다.</p>
 *
 * @see ApiResponseAdvice
 */
@Component
@Slf4j
public class RequestTimingFilter implements Filter {

    /**
     * 요청별 시작 시간을 저장하는 ThreadLocal 변수.
     * <p>
     * 각 요청 스레드마다 독립적인 시작 시간을 관리하며,
     * 요청 처리 완료 후 반드시 {@link #remove()}로 정리해야 합니다.
     * </p>
     */
    private static final ThreadLocal<Instant> START_TIME = new ThreadLocal<>();

    /**
     * 현재 요청의 시작 시간을 반환합니다.
     *
     * @return 요청 시작 시간 (Instant), 설정되지 않은 경우 null
     */
    public static Instant getStartTime() {
        return START_TIME.get();
    }

    /**
     * ThreadLocal 에 저장된 시작 시간을 제거합니다.
     * <p>
     * 메모리 누수 방지를 위해 요청 처리 완료 후 반드시 호출되어야 합니다.
     * </p>
     */
    private static void remove() {
        START_TIME.remove();
    }

    /**
     * HTTP 요청이 들어올 때 시작 시간을 기록하고,
     * 필터 체인 실행 후 ThreadLocal 을 정리합니다.
     *
     * @param request  서블릿 요청
     * @param response 서블릿 응답
     * @param chain    필터 체인
     * @throws IOException      I/O 예외 발생 시
     * @throws ServletException 서블릿 예외 발생 시
     */
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        // 요청 시작 시간 기록
        Instant startTime = Instant.now();
        START_TIME.set(startTime);

        if (log.isDebugEnabled()) {
            log.debug("Request timing started at: {}", startTime);
        }

        try {
            // 다음 필터 또는 서블릿으로 요청 전달
            chain.doFilter(request, response);

        } catch (Exception e) {
            // 예외 발생 시에도 로깅 후 재전파
            log.error("Exception occurred during request processing", e);
            throw e;

        } finally {
            // ThreadLocal 정리 (메모리 누수 방지)
            if (log.isDebugEnabled()) {
                Instant endTime = Instant.now();
                long durationMs = java.time.Duration.between(startTime, endTime).toMillis();
                log.debug("Request completed in {} ms", durationMs);
            }
            remove();
        }
    }
}
