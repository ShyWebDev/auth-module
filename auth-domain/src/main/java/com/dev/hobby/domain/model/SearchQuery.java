package com.dev.hobby.domain.model;

import java.time.Duration;
import java.time.ZonedDateTime;
import java.util.Map;

import lombok.Builder;
import lombok.Getter;

/**
 * 검색 쿼리 도메인 모델
 *
 */
@Getter
@Builder
public class SearchQuery {

    private String id;
    /**
     * 검색 쿼리 고유 ID (UUID)
     */
    private final String queryId;
    /**
     * 검색 파라미터 (key-value 형태)
     */
    private Map<String, Object> searchParams;

    /**
     * 만료 시간 (Asia/Seoul 타임존)
     */
    private final ZonedDateTime expiresDateTime;

    /**
     * 생성 시간 (Asia/Seoul 타임존)
     */
    private final ZonedDateTime createDateTime;

    /**
     * 클라이언트 IP 주소 (보안 감사용)
     */
    private final String clientIp;

    /**
     * 검색 쿼리가 만료되었는지 확인
     *
     * @return 만료 여부
     */
    public boolean isExpired() {
        if (expiresDateTime == null) {
            return true;
        }
        return ZonedDateTime.now().isAfter(expiresDateTime);
    }

    // ============================================================
    // Object Methods Override
    // ============================================================
    @Override
    public String toString() {
        return String.format(
                "SearchQuery{queryId='%s', expiresDate=%s}",
                queryId,
                expiresDateTime);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SearchQuery that = (SearchQuery) o;
        return queryId.equals(that.queryId);
    }

    @Override
    public int hashCode() {
        return queryId.hashCode();
    }


}
