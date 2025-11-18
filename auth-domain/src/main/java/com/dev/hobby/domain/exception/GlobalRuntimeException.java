package com.dev.hobby.domain.exception;

import java.util.HashMap;
import java.util.Map;

public class GlobalRuntimeException extends RuntimeException {

    /**
     * 메시지 키 (messages.properties)
     */
    private final String messageKey;


    /**
     * Named Parameter 맵
     */
    private final Map<String, Object> params;

    /**
     * GlobalRuntimeException을 생성합니다.
     *
     * @param messageKey 메시지 키 (messages.properties의 키)
     */
    public GlobalRuntimeException(String messageKey) {
        super(messageKey);
        this.messageKey = messageKey;
        this.params = new HashMap<>();
    }

    /**
     * Map 파라미터와 함께 GlobalRuntimeException을 생성합니다.
     *
     * @param messageKey 메시지 키
     * @param params Named Parameter 맵
     */
    public GlobalRuntimeException(String messageKey, Map<String, Object> params) {
        super(messageKey);
        this.messageKey = messageKey;
        this.params = params != null ? params : new HashMap<>();
    }

    /**
     * 단일 파라미터 편의 생성자.
     *
     * @param messageKey 메시지 키
     * @param paramName 파라미터 이름
     * @param paramValue 파라미터 값
     */
    public GlobalRuntimeException(String messageKey, String paramName, Object paramValue) {
        super(messageKey);
        this.messageKey = messageKey;
        this.params = new HashMap<>();
        this.params.put(paramName, paramValue);
    }

    /**
     * 원인 예외와 함께 GlobalRuntimeException을 생성합니다.
     *
     * @param messageKey 메시지 키
     * @param cause 원인 예외
     */
    public GlobalRuntimeException(String messageKey, Throwable cause) {
        super(messageKey, cause);
        this.messageKey = messageKey;
        this.params = new HashMap<>();
    }

    /**
     * 원인 예외 및 Map 파라미터와 함께 GlobalRuntimeException을 생성합니다.
     *
     * @param messageKey 메시지 키
     * @param cause 원인 예외
     * @param params Named Parameter 맵
     */
    public GlobalRuntimeException(String messageKey, Throwable cause, Map<String, Object> params) {
        super(messageKey, cause);
        this.messageKey = messageKey;
        this.params = params != null ? params : new HashMap<>();
    }

    /**
     * 메시지 키를 반환합니다.
     */
    public String getMessageKey() {
        return messageKey;
    }

    /**
     * Named Parameter 맵을 반환합니다.
     */
    public Map<String, Object> getParams() {
        return params;
    }

    /**
     * 파라미터가 있는지 확인합니다.
     */
    public boolean hasParams() {
        return params != null && !params.isEmpty();
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(getClass().getName())
                .append(": messageKey='").append(messageKey).append("'");

        if (hasParams()) {
            sb.append(", params=").append(params);
        }

        if (getCause() != null) {
            sb.append(", cause=").append(getCause().getClass().getSimpleName());
        }

        return sb.toString();
    }
}