package com.dev.hobby.domain.usecase;


import java.util.List;

import lombok.Getter;

/**
 * 페이지 결과 (도메인 모델)
 * - Framework 독립적
 * - 순수 Java
 */
@Getter
public class CursorResult<T>{
    /**
     * 현재 페이지의 데이터 목록
     */
    private final List<T> content;

    /**
     * 다음 페이지 조회를 위한 커서
     * Base64로 인코딩된 마지막 요소의 sequenceId
     */
    private final String nextCursor;

    /**
     * 다음 페이지 존재 여부
     */
    private final boolean hasNext;

    /**
     * 요청한 페이지 크기
     */
    private final int size;

    /**
     * 현재 페이지의 실제 요소 수
     */
    private final int numberOfElements;

    /**
     * CursorResult 생성자
     *
     * @param content 현재 페이지 데이터 (null이면 빈 리스트로 초기화)
     * @param nextCursor 다음 페이지 커서 (null 가능)
     * @param hasNext 다음 페이지 존재 여부
     * @param size 요청한 페이지 크기
     */
    public CursorResult(List<T> content, String nextCursor, boolean hasNext, int size) {
        this.content = content != null ? content : List.of();
        this.nextCursor = nextCursor;
        this.hasNext = hasNext;
        this.size = size;
        this.numberOfElements = this.content.size();
    }
}
