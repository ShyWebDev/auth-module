package com.dev.hobby.inbound.global.exception;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.dev.hobby.domain.exception.GlobalRuntimeException;
import com.dev.hobby.inbound.global.dto.ApiResponse;
import com.dev.hobby.inbound.global.util.MessageSourceAccessor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

/**
 * 전역 예외 처리 핸들러
 * <p>
 * Spring MVC 에서 발생하는 모든 예외를 중앙에서 처리하여
 * 일관된 에러 응답 형식을 제공합니다.
 * </p>
 *
 */
@RestControllerAdvice
@RequiredArgsConstructor
@Slf4j
public class GlobalExceptionHandler {

    private final MessageSourceAccessor messageSourceAccessor;

    /**
     * Bean Validation 검증 실패 처리
     * <p>
     * {@code @Valid} 또는 {@code @Validated} 애노테이션으로 인한
     * 요청 본문(DTO) 검증 실패 시 발생합니다.
     * </p>
     *
     * @param ex      검증 예외
     * @param request 웹 요청 정보
     * @return 400 Bad Request 응답 (필드별 에러 목록 포함)
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidationException(
            MethodArgumentNotValidException ex,
            WebRequest request) {

        BindingResult bindingResult = ex.getBindingResult();
        List<ApiResponse.ErrorDetail> errorDetails = new ArrayList<>();

        // 각 필드별 검증 오류를 ErrorDetail 로 변환
        for (FieldError fieldError : bindingResult.getFieldErrors()) {
            // 1. 메시지 코드 추출
            String messageKey = fieldError.getDefaultMessage();

            // 2. 제약 조건 속성 값 추출 (arguments 에서)
            Map<String, Object> params = extractValidationParams(fieldError);

            // 3. 다국어 메시지 조회 및 Named Parameter 치환
            String localizedMessage = messageSourceAccessor.getMessage(
                    messageKey,
                    params);

            // 4. ErrorDetail 생성
            ApiResponse.ErrorDetail error = new ApiResponse.ErrorDetail(
                    messageKey,
                    localizedMessage
            );

            errorDetails.add(error);
        }

        // 로깅 (WARN 레벨 - 클라이언트 오류)
        log.warn("Validation failed for request [{}]: {} field errors",
                 request.getDescription(false),
                 errorDetails.size());

        if (log.isDebugEnabled()) {
            errorDetails.forEach(error ->
                                         log.debug("  - Field error: {}", error));
        }

        return ResponseEntity
                .badRequest()
                .body(ApiResponse.errors(errorDetails));
    }

    /**
     * FieldError 의 arguments 에서 제약 조건 속성 값을 추출합니다
     * <p>
     * Spring Validation 은 제약 조건 속성을 arguments 배열에 저장합니다.
     * 예: @Size(min=3, max=20) → arguments = [20, 3, ...]
     * </p>
     *
     * @param fieldError FieldError 객체
     * @return 속성 이름과 값의 맵
     */
    private Map<String, Object> extractValidationParams(FieldError fieldError) {
        Map<String, Object> params = new HashMap<>();
        Object[] arguments = fieldError.getArguments();

        if (arguments == null || arguments.length == 0) {
            return params;
        }

        String code = fieldError.getCode();

        // @Size 제약 조건
        if ("Size".equals(code) && arguments.length >= 3) {
            params.put("max", arguments[1]);  // arguments[1] = max
            params.put("min", arguments[2]);  // arguments[2] = min
        }
        // @Min 제약 조건
        else if ("Min".equals(code) && arguments.length >= 2) {
            params.put("value", arguments[1]);  // arguments[1] = value
        }
        // @Max 제약 조건
        else if ("Max".equals(code) && arguments.length >= 2) {
            params.put("value", arguments[1]);  // arguments[1] = value
        }
        // @Length 제약 조건 (Hibernate Validator)
        else if ("Length".equals(code) && arguments.length >= 3) {
            params.put("max", arguments[1]);
            params.put("min", arguments[2]);
        }

        return params;
    }

    /**
     * 비즈니스 로직 예외 처리
     * <p>
     * 도메인 계층에서 발생하는 커스텀 예외를 처리합니다.
     * {@link GlobalRuntimeException}은 HTTP 상태 코드를 포함할 수 있습니다.
     * </p>
     *
     * @param ex      비즈니스 예외
     * @param request 웹 요청 정보
     * @return 동적 HTTP 상태 코드 응답
     */
    @ExceptionHandler(GlobalRuntimeException.class)
    public ResponseEntity<ApiResponse<Void>> handleGlobalRuntimeException(
            GlobalRuntimeException ex,
            WebRequest request) {

        String message = messageSourceAccessor.getMessage(ex.getMessageKey(), ex.getParams());

        // 로깅: 비즈니스 예외 발생
        log.warn("Business exception occurred: messageKey={}, message={}, request={}",
                 ex.getMessageKey(),
                 message,
                 request.getDescription(false));

        // DEBUG 레벨에서 Named Parameters 상세 로깅
        if (log.isDebugEnabled() && ex.getParams() != null && !ex.getParams().isEmpty()) {
            log.debug("  - Named Parameters: {}", ex.getParams());
        }

        return ResponseEntity
                .badRequest()
                .body(ApiResponse.error(ex.getMessageKey(), message));
    }

    /**
     * 예상치 못한 서버 오류 처리
     * <p>
     * 다른 핸들러에서 처리되지 않은 모든 예외를 처리합니다.
     * 보안을 위해 상세한 오류 정보는 로그에만 기록하고,
     * 클라이언트에는 일반적인 오류 메시지만 반환합니다.
     * </p>
     *
     * @param ex      예외
     * @param request 웹 요청 정보
     * @return 500 Internal Server Error 응답
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleException(
            Exception ex,
            WebRequest request) {

        // 상세 로깅 (스택 트레이스 포함)
        log.error("Unexpected error occurred for request [{}]: {}",
                  request.getDescription(false),
                  ex.getMessage(),
                  ex);

        // 클라이언트에는 일반적인 메시지만 반환 (보안)
        String message = messageSourceAccessor.getMessage("error.internal.server");

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error(
                        "error.internal.server",
                        message));
    }
}
