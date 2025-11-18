package com.dev.hobby.outbound.document;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Date;
import java.util.Map;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * 검색 조건 저장 Document (MongoDB)
 * - 모든 검색 조건과 메타데이터를 searchParams Map에 저장
 * - TTL 인덱스로 자동 만료 처리
 */
@Document(collection = "search_queries")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
public class SearchQueryDocument {
    /**
     * MongoDB ObjectId
     */
    @Id
    private String id;

    /**
     * 검색 조건 고유 ID (UUID)
     */
    private String queryId;

    /**
     * 검색 조건 및 메타데이터 (모든 정보 포함)
     */
    private Map<String, Object> searchParams;

    /**
     * TTL 인덱스: 이 시간 이후 MongoDB가 자동으로 문서 삭제
     */
    @Indexed(expireAfterSeconds = 3600) // 1시간
    private Date expiresDate;

    /**
     * 생성 시간
     */
    private Date createDate;

    /**
     * 클라이언트 IP 주소 (보안 감사용)
     */
    private String clientIp;

    /**
     * 만료 시간을 ZonedDateTime으로 반환
     */
    public ZonedDateTime getExpiresDateTime() {
        if (expiresDate == null) {
            return null;
        }
        return expiresDate.toInstant()
                .atZone(ZoneId.of("Asia/Seoul"));
    }

    /**
     * 생성 시간을 ZonedDateTime으로 반환
     */
    public ZonedDateTime getCreateDateTime() {
        if (createDate == null) {
            return null;
        }
        return createDate.toInstant()
                .atZone(ZoneId.of("Asia/Seoul"));
    }
}
