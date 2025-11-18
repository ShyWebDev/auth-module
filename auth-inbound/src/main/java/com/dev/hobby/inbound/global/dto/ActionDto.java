package com.dev.hobby.inbound.global.dto;

import java.util.Map;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.ToString;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;

/**
 * HATEOAS 액션 메타데이터
 *
 * <p>RESTful API 의 각 엔드포인트 호출 방법을 자세히 설명하는 불변 객체
 *
 * <p>주요 기능:
 * <ul>
 *   <li>HTTP 메서드 및 URL 정보</li>
 *   <li>요청 본문 스키마 (POST/PUT)</li>
 *   <li>쿼리 파라미터 스키마 (GET)</li>
 *   <li>검증 규칙 및 예제</li>
 * </ul>
 */
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@ToString
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ActionDto{

    /**
     * 기본 Content-Type
     */
    private static final String DEFAULT_CONTENT_TYPE = MediaType.APPLICATION_JSON_VALUE;

    /**
     * 링크 관계 타입 (Link Relation Type)
     * <p>
     * 이 링크가 현재 리소스와 어떤 관계인지 나타냅니다.
     * </p>
     *
     * @see <a href="https://www.iana.org/assignments/link-relations/">IANA Link Relations</a>
     */
    private String rel;

    /**
     * 링크 URI (템플릿 가능)
     * <p>
     * URI 템플릿 형식을 지원합니다 (RFC 6570).
     * </p>
     */
    private String href;

    /**
     * 액션 제목/이름
     * <p>
     * 사람이 읽을 수 있는 액션 이름 또는 고유 식별자입니다.
     * </p>
     */
    private String title;

    /**
     * HTTP 메서드
     * <p>
     * 이 액션을 수행하기 위한 HTTP 메서드입니다.
     * </p>
     */
    private String method;

    /**
     * Content-Type (요청 본문의 미디어 타입)
     * <p>
     * POST, PUT, PATCH 요청 시 본문의 형식을 나타냅니다.
     * </p>
     * <p><strong>기본값:</strong> {@code application/json}</p>
     */
    private String contentType;

    /**
     * 요청 스키마 (POST, PUT, PATCH 용)
     * <p>
     * 요청 본문의 구조 간략히 정의합니다.
     */
    private Map<String, Object> requestSchema;

    /**
     * 액션 설명
     * <p>
     * 이 액션이 수행하는 작업에 대한 자세한 설명입니다.
     * </p>
     */
    private String description;


    /**
     * 단순 GET 액션 생성
     * <p>
     * 가장 기본적인 조회 액션을 생성합니다.
     * </p>
     *
     * @param rel         링크 관계 타입 (예: "self", "collection")
     * @param href        URI
     * @param title       액션 제목 (예: "get-user")
     * @param description 설명
     * @return GET 액션
     */
    public static ActionDto simpleGet(String rel,
                                      String href,
                                      String title,
                                      String description) {
        return ActionDto.builder()
                .rel(rel)
                .href(href)
                .title(title)
                .method(HttpMethod.GET.name())
                .contentType(DEFAULT_CONTENT_TYPE)
                .description(description)
                .build();
    }

}
