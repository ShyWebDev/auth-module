package com.dev.hobby.inbound.global.constants;

/**
 * 페이징 기본값 상수
 *
 * <p>Enum 을 사용한 타입 안전한 상수 관리</p>
 * <p>인스턴스 생성을 방지하면서 static 상수만 제공</p>
 */
public enum PageDefaults {
    ;  // 인스턴스 없음 (유틸리티 Enum)

    /** 기본 페이지 번호 */
    public static final int DEFAULT_PAGE = 0;

    /** 기본 페이지 크기 (오프셋 & 커서 공통) */
    public static final int DEFAULT_SIZE = 20;

    /** 최소 페이지 크기 */
    public static final int MIN_SIZE = 1;

    /** 최대 페이지 크기 (오프셋 & 커서 공통) */
    public static final int MAX_SIZE = 100;

    /** 기본 페이지 번호 (문자열) */
    public static final String DEFAULT_PAGE_STR = "0";

    /** 기본 페이지 크기 (문자열) */
    public static final String DEFAULT_SIZE_STR = "20";

    /** 최대 페이지 크기 (문자열 오프셋 & 커서 공통) */
    public static final String MAX_SIZE_STR = "100";
}
