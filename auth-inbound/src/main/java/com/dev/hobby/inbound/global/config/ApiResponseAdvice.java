package com.dev.hobby.inbound.global.config;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

import lombok.extern.slf4j.Slf4j;

import com.dev.hobby.inbound.global.annotation.PayloadVersion;
import com.dev.hobby.inbound.global.dto.ApiResponse;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.lang.Nullable;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;


/**
 * API 응답 공통 처리 Advice
 *
 * <p>ApiResponse 에 메타데이터 자동 주입</p>
 * <ul>
 *   <li>version: @PayloadVersion 또는 기본값</li>
 *   <li>timestamp: ISO-8601 포맷</li>
 *   <li>duration: 요청 처리 시간(초 단위)</li>
 * </ul>
 */
@RestControllerAdvice
@Slf4j
public class ApiResponseAdvice implements ResponseBodyAdvice<Object> {

    private static final String DEFAULT_VERSION = "1.0.0";
    private static final DateTimeFormatter TIMESTAMP_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSSXXX");
    private static final double NANOS_TO_SECONDS = 1_000_000_000.0;
    /**
     * ApiResponse 타입 응답만 처리
     *
     * <p>지원 타입:</p>
     * <ul>
     *   <li>ApiResponse</li>
     *   <li>ResponseEntity&lt;ApiResponse&lt;?&gt;&gt;</li>
     * </ul>
     */
    @Override
    public boolean supports(MethodParameter returnType,
                            @Nullable Class<? extends HttpMessageConverter<?>> converterType) {

        log.debug("Checking supports for return type: {}", returnType.getParameterType());

        // ResponseEntity<ApiResponse<?>> 처리
        if (returnType.getGenericParameterType() instanceof ParameterizedType parameterizedType) {
            Type[] actualTypeArguments = parameterizedType.getActualTypeArguments();
            if (actualTypeArguments.length > 0) {
                Type actualType = actualTypeArguments[0];

                // ApiResponse 또는 하위 타입 체크
                if (actualType instanceof Class<?> clazz) {
                    boolean supports = ApiResponse.class.isAssignableFrom(clazz);
                    log.debug("Generic type check: {}, supports: {}", clazz, supports);
                    return supports;
                }

                // ApiResponse<T> 형태 체크
                if (actualType instanceof ParameterizedType innerType) {
                    Type rawType = innerType.getRawType();
                    if (rawType instanceof Class<?> clazz) {
                        boolean supports = ApiResponse.class.isAssignableFrom(clazz);
                        log.debug("Nested generic type check: {}, supports: {}", clazz, supports);
                        return supports;
                    }
                }
            }
        }

        // ApiResponse 직접 반환
        boolean supports = ApiResponse.class.isAssignableFrom(returnType.getParameterType());
        log.debug("Direct type check: {}, supports: {}", returnType.getParameterType(), supports);
        return supports;
    }

    /**
     * 응답 전송 전 메타데이터 주입
     *
     * @param body 원본 응답 body
     * @return 메타데이터가 주입된 ApiResponse
     */
    @Override
    public Object beforeBodyWrite(@Nullable Object body,
                                  @Nullable MethodParameter returnType,
                                  @Nullable MediaType selectedContentType,
                                  @Nullable Class<? extends HttpMessageConverter<?>> selectedConverterType,
                                  @Nullable ServerHttpRequest request,
                                  @Nullable ServerHttpResponse response) {

        log.debug("beforeBodyWrite called with body type: {}",
                  body != null ? body.getClass() : "null");

        if (!(body instanceof ApiResponse<?> apiResponse)) {
            log.warn("Body is not ApiResponse type: {}",
                     body != null ? body.getClass() : "null");
            return body;
        }

        // 메타데이터 수집
        String version = extractVersion(apiResponse);
        String timestamp = formatCurrentTimestamp();
        double duration = calculateDuration();

        // 메타데이터 주입
        ApiResponse<?> enrichedResponse = apiResponse.withMeta(version, timestamp, duration);

        log.debug("Metadata injected - version: {}, timestamp: {}, duration: {}s",
                  version, timestamp, duration);

        return enrichedResponse;
    }

    /**
     * Payload 의 @PayloadVersion 추출
     *
     * <p>우선순위:</p>
     * <ol>
     *   <li>Payload 클래스의 @PayloadVersion</li>
     *   <li>DEFAULT_VERSION (1.0.0)</li>
     * </ol>
     *
     * @param apiResponse API 응답
     * @return 버전 문자열
     */
    private String extractVersion(ApiResponse<?> apiResponse) {
        Object payload = apiResponse.payload();
        if (payload == null) {
            log.debug("Payload is null, using default version");
            return DEFAULT_VERSION;
        }

        PayloadVersion annotation = payload.getClass()
                .getAnnotation(PayloadVersion.class);

        String version = (annotation != null) ? annotation.value() : DEFAULT_VERSION;
        log.debug("Extracted version: {} from payload type: {}",
                  version, payload.getClass().getSimpleName());

        return version;
    }

    /**
     * 현재 시각을 ISO-8601 포맷으로 변환
     *
     * <p>포맷: yyyy-MM-dd'T'HH:mm:ss.SSSXXX</p>
     * <p>예: 2024-01-01T12:34:56.789+09:00</p>
     *
     * @return ISO-8601 포맷 타임스탬프
     */
    private String formatCurrentTimestamp() {
        try {
            String timestamp = ZonedDateTime.now().format(TIMESTAMP_FORMATTER);
            log.trace("Generated timestamp: {}", timestamp);
            return timestamp;
        } catch (Exception e) {
            log.error("Failed to format timestamp", e);
            return ZonedDateTime.now().toString();  // 폴백
        }
    }

    /**
     * 요청 처리 소요 시간 계산
     *
     * <p>{@link RequestTimingFilter}에서 기록한 시작 시간을 기준으로
     * 현재 시각까지의 경과 시간을 초 단위로 계산합니다.</p>
     *
     * <p><strong>주의:</strong> RequestTimingFilter가 등록되지 않았거나
     * ThreadLocal이 정리된 경우 0.0을 반환합니다.</p>
     *
     * @return 소요 시간 (초 단위, 소수점 9자리), 시작 시간이 없으면 0.0
     */
    private double calculateDuration() {
        Instant startTime = RequestTimingFilter.getStartTime();

        if (startTime == null) {
            log.warn("Start time not found, returning 0.0");
            return 0.0;
        }

        double duration = Duration.between(startTime, Instant.now()).toNanos() / NANOS_TO_SECONDS;
        log.trace("Calculated duration: {}s", duration);

        return duration;
    }
}
