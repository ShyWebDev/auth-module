package com.dev.hobby.inbound.global.util;

import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import lombok.RequiredArgsConstructor;

import org.springframework.context.MessageSource;
import org.springframework.context.NoSuchMessageException;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

import org.springframework.lang.Nullable;

/**
 * MessageSource 접근 유틸리티
 * <p>
 * Spring MessageSource를 래핑하여 다국어 메시지 조회를 간편하게 합니다.
 * 위치 기반 파라미터와 Named Parameter를 모두 지원하며,
 * 자동으로 상호 변환하여 유연하게 처리합니다.
 * </p>
 *
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class MessageSourceAccessor {

    /**
     * Named Parameter 플레이스홀더 패턴: {paramName}
     */
    private static final Pattern NAMED_PARAM_PATTERN = Pattern.compile("\\{(\\w+)}");

    private final MessageSource messageSource;

    /**
     * 메시지 키로 다국어 메시지를 조회합니다 (파라미터 없음)
     * <p>
     * 현재 로케일(LocaleContextHolder)을 기반으로 메시지를 조회합니다.
     * Accept-Language 헤더가 자동으로 반영됩니다.
     * </p>
     *
     * @param code 메시지 키
     * @return 다국어 메시지
     * @throws NoSuchMessageException 메시지 키가 존재하지 않으면 발생
     */
    public String getMessage(String code) {
        return getMessage(code, (Object[]) null);
    }

    /**
     * 단일 파라미터로 다국어 메시지를 조회합니다
     * <p>
     * 편의 메서드: 단일 파라미터를 배열로 감싸서 처리합니다.
     * </p>
     *
     * @param code 메시지 키
     * @param arg  단일 파라미터
     * @return 다국어 메시지
     * @throws NoSuchMessageException 메시지 키가 존재하지 않으면 발생
     */
    public String getMessage(String code, Object arg) {
        return getMessage(code, new Object[]{arg});
    }

    /**
     * 위치 기반 파라미터로 다국어 메시지를 조회합니다
     * <p>
     * 메시지 템플릿이 Named Parameter를 사용하는 경우,
     * 자동으로 위치 기반 인덱스에 매핑하여 치환합니다.
     * </p>
     *
     * @param code 메시지 키
     * @param positionalArgs 위치 기반 파라미터 배열
     * @return 다국어 메시지
     * @throws NoSuchMessageException 메시지 키가 존재하지 않으면 발생
     */
    public String getMessage(String code, @Nullable Object[] positionalArgs) {
        Locale locale = LocaleContextHolder.getLocale();

        try {
            // 1. Spring MessageSource에서 메시지 조회 (위치 기반 파라미터 처리 시도)
            String message = messageSource.getMessage(code, positionalArgs, locale);

            // 2. 파라미터가 없으면 그대로 반환
            if (positionalArgs == null || positionalArgs.length == 0) {
                log.debug("Message retrieved without params: code={}, locale={}", code, locale);
                return message;
            }

            // 3. Named Parameter가 남아있으면 위치 기반으로 치환
            if (hasNamedParameters(message)) {
                message = replaceNamedParametersWithPositionalArgs(message, positionalArgs);
            }

            log.debug("Message retrieved: code={}, locale={}, args={}",
                      code, locale, positionalArgs);

            return message;

        } catch (NoSuchMessageException e) {
            log.warn("Message not found: code={}, locale={}", code, locale);
            throw e;
        }
    }

    /**
     * Named Parameter로 다국어 메시지를 조회합니다
     * <p>
     * 메시지 템플릿이 위치 기반 파라미터를 사용하는 경우,
     * 자동으로 Named Parameter 키를 위치 인덱스로 변환하여 처리합니다.
     * </p>
     *
     * @param code   메시지 키
     * @param params Named Parameter 맵
     * @return 다국어 메시지
     * @throws NoSuchMessageException 메시지 키가 존재하지 않으면 발생
     */
    public String getMessage(String code, @Nullable Map<String, Object> params) {
        Locale locale = LocaleContextHolder.getLocale();

        try {
            // 1. 위치 기반 파라미터 추출
            Object[] positionalArgs = extractPositionalArgs(params);

            // 2. Spring MessageSource에서 메시지 조회 (위치 기반 파라미터 처리)
            String message = messageSource.getMessage(code, positionalArgs, locale);

            // 3. 파라미터가 없으면 그대로 반환
            if (params == null || params.isEmpty()) {
                log.debug("Message retrieved without params: code={}, locale={}", code, locale);
                return message;
            }

            // 4. Named Parameter 치환 (위치 기반 제외)
            message = replaceNamedParameters(message, params);

            // 5. 여전히 Named Parameter가 남아있으면 맵 값 순서로 치환
            if (hasNamedParameters(message)) {
                Object[] values = extractNonPositionalValues(params);
                message = replaceNamedParametersWithPositionalArgs(message, values);
            }

            log.debug("Message retrieved: code={}, locale={}, params={}", code, locale, params);
            return message;

        } catch (NoSuchMessageException e) {
            log.warn("Message not found: code={}, locale={}", code, locale);
            throw e;
        }
    }


    /**
     * 메시지 키 존재 여부 확인
     * <p>
     * 예외를 발생시키지 않고 메시지 키의 존재 여부만 확인합니다.
     * </p>
     *
     * @param code 메시지 키
     * @return 메시지 키가 존재하면 true
     */
    public boolean hasMessage(String code) {
        try {
            getMessage(code);
            return true;
        } catch (NoSuchMessageException e) {
            return false;
        }
    }

    /**
     * 현재 로케일 조회
     * <p>
     * Accept-Language 헤더를 기반으로 Spring이 설정한 현재 로케일을 반환합니다.
     * </p>
     *
     * @return 현재 로케일 (예: ko_KR, en_US)
     */
    public Locale getCurrentLocale() {
        return LocaleContextHolder.getLocale();
    }

    /**
     * 메시지에 Named Parameter가 포함되어 있는지 확인합니다
     *
     * @param message 메시지
     * @return Named Parameter가 있으면 true
     */
    private boolean hasNamedParameters(String message) {
        if (message == null) {
            return false;
        }
        return NAMED_PARAM_PATTERN.matcher(message).find();
    }

    /**
     * 파라미터 맵에서 위치 기반 파라미터를 추출하여 배열로 변환합니다
     *
     * @param params 파라미터 맵
     * @return 위치 기반 파라미터 배열 (없으면 null)
     */
    @Nullable
    private Object[] extractPositionalArgs(@Nullable Map<String, Object> params) {
        if (params == null || params.isEmpty()) {
            return null;
        }

        // 숫자 키만 추출하여 정렬
        Object[] args = params.entrySet().stream()
                .filter(entry -> entry.getKey().matches("\\d+"))  // 숫자 키만
                .sorted((e1, e2) -> {
                    int index1 = Integer.parseInt(e1.getKey());
                    int index2 = Integer.parseInt(e2.getKey());
                    return Integer.compare(index1, index2);
                })
                .map(Map.Entry::getValue)
                .toArray();

        return args.length > 0 ? args : null;
    }

    /**
     * 파라미터 맵에서 위치 기반이 아닌 값들을 순서대로 추출합니다
     *
     * @param params 파라미터 맵
     * @return 위치 기반이 아닌 값들의 배열
     */
    private Object[] extractNonPositionalValues(@Nullable Map<String, Object> params) {
        if (params == null || params.isEmpty()) {
            return new Object[0];
        }

        return params.entrySet().stream()
                .filter(entry -> !entry.getKey().matches("\\d+"))  // 숫자 키 제외
                .map(Map.Entry::getValue)
                .toArray();
    }

    /**
     * Named Parameter를 치환합니다
     *
     * @param template 메시지 템플릿
     * @param params   Named Parameter 맵
     * @return 치환된 메시지
     */
    private String replaceNamedParameters(String template, Map<String, Object> params) {
        if (template == null || params == null || params.isEmpty()) {
            return template;
        }

        StringBuilder result = new StringBuilder();
        Matcher matcher = NAMED_PARAM_PATTERN.matcher(template);

        int lastIndex = 0;
        while (matcher.find()) {
            result.append(template, lastIndex, matcher.start());

            String key = matcher.group(1);

            // 숫자 키는 건너뛰기
            if (key.matches("\\d+")) {
                result.append(matcher.group(0));
            } else if (params.containsKey(key)) {
                result.append(params.get(key));
            } else {
                result.append(matcher.group(0));
            }

            lastIndex = matcher.end();
        }

        result.append(template.substring(lastIndex));
        return result.toString();
    }

    /**
     * Named Parameter를 위치 기반 배열 값으로 치환합니다
     * <p>
     * 메시지의 Named Parameter 순서대로 배열 값을 매핑합니다.
     * </p>
     *
     * @param template 메시지 템플릿
     * @param args     위치 기반 파라미터 배열
     * @return 치환된 메시지
     */
    private String replaceNamedParametersWithPositionalArgs(String template, Object[] args) {
        if (template == null || args == null || args.length == 0) {
            return template;
        }

        StringBuilder result = new StringBuilder();
        Matcher matcher = NAMED_PARAM_PATTERN.matcher(template);

        int lastIndex = 0;
        int argIndex = 0;

        while (matcher.find()) {
            result.append(template, lastIndex, matcher.start());

            String key = matcher.group(1);

            // 숫자 키는 건너뛰기 (이미 처리됨)
            if (key.matches("\\d+")) {
                result.append(matcher.group(0));
            } else if (argIndex < args.length) {
                // Named Parameter를 순서대로 치환
                result.append(args[argIndex++]);
            } else {
                result.append(matcher.group(0));
            }

            lastIndex = matcher.end();
        }

        result.append(template.substring(lastIndex));
        return result.toString();
    }
}
