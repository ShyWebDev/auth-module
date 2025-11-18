package com.dev.hobby.inbound.global.util;

import java.util.List;

import com.dev.hobby.inbound.global.dto.ActionDto;
import com.dev.hobby.inbound.global.dto.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * ResponseEntity 생성 헬퍼 클래스
 *
 * <p>API 응답 생성의 일관성을 보장하고 중복 코드를 제거합니다.</p>
 * <p>HATEOAS 링크를 포함한 표준화된 응답을 생성합니다.</p>
 */
@Component
public class ResponseEntityBuilder {
    /**
     * 200 OK 응답 생성
     *
     * @param data 응답 데이터
     * @param links HATEOAS 링크 목록
     * @param <T> 응답 데이터 타입
     * @return ResponseEntity with 200 OK
     */
    public <T> ResponseEntity<ApiResponse<T>> ok(T data, List<ActionDto> links) {
        return ResponseEntity
                .ok()
                .body(ApiResponse.success(data, links));
    }

    /**
     * 200 OK 응답 생성 (링크 없음)
     *
     * @param data 응답 데이터
     * @param <T> 응답 데이터 타입
     * @return ResponseEntity with 200 OK
     */
    public <T> ResponseEntity<ApiResponse<T>> ok(T data) {
        return ok(data, List.of());
    }

    /**
     * 201 Created 응답 생성
     *
     * @param data 응답 데이터
     * @param links HATEOAS 링크 목록
     * @param location Location 헤더 URI
     * @param <T> 응답 데이터 타입
     * @return ResponseEntity with 201 Created + Location header
     */
    public <T> ResponseEntity<ApiResponse<T>> created(T data, List<ActionDto> links, URI location) {
        return ResponseEntity
                .created(location)
                .body(ApiResponse.success(data, links));
    }

    /**
     * 201 Created 응답 생성 (resourceId로 Location 자동 생성)
     *
     * @param data 응답 데이터
     * @param links HATEOAS 링크 목록
     * @param resourcePath 리소스 경로 (예: "/api/users/")
     * @param resourceId 리소스 ID
     * @param <T> 응답 데이터 타입
     * @return ResponseEntity with 201 Created + Location header
     */
    public <T> ResponseEntity<ApiResponse<T>> created(T data, List<ActionDto> links,
                                                             String resourcePath, String resourceId) {
        URI location = URI.create(resourcePath + resourceId);
        return created(data, links, location);
    }

    /**
     * 201 Created (현재 요청 URI + resourceId 추가)
     *
     * <p>POST /api/v1/users → Location: /api/v1/users/{userId}</p>
     *
     * @param data 응답 데이터
     * @param links HATEOAS 링크
     * @param resourceId 생성된 리소스 ID
     * @return ResponseEntity with 201 Created
     */
    public <T> ResponseEntity<ApiResponse<T>> createdWithId(
            T data,
            List<ActionDto> links,
            String resourceId) {

        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(resourceId)
                .toUri();

        return created(data, links, location);
    }

    /**
     * 201 Created (현재 요청 URI 그대로 사용)
     *
     * <p>배치 생성이나 컬렉션 리소스 생성 시 사용</p>
     * <p>POST /api/v1/users/batch → Location: /api/v1/users/batch</p>
     *
     * @param data 응답 데이터
     * @param links HATEOAS 링크
     * @return ResponseEntity with 201 Created
     */
    public <T> ResponseEntity<ApiResponse<T>> createdAtCurrentUri(
            T data,
            List<ActionDto> links) {

        URI location = ServletUriComponentsBuilder
                .fromCurrentRequestUri()
                .build()
                .toUri();

        return created(data, links, location);
    }


    /**
     * 202 Accepted 응답 생성 (비동기 처리용)
     *
     * @param data 응답 데이터 (일반적으로 jobId 또는 taskId)
     * @param links HATEOAS 링크 목록 (상태 확인 링크 포함)
     * @param <T> 응답 데이터 타입
     * @return ResponseEntity with 202 Accepted
     */
    public <T> ResponseEntity<ApiResponse<T>> accepted(T data, List<ActionDto> links) {
        return ResponseEntity
                .status(HttpStatus.ACCEPTED)
                .body(ApiResponse.success(data, links));
    }

    /**
     * 204 No Content 응답 생성
     *
     * @return ResponseEntity with 204 No Content
     */
    public ResponseEntity<Void> noContent() {
        return ResponseEntity
                .noContent()
                .build();
    }

    /**
     * 204 No Content 응답 생성 (ApiResponse 래퍼 사용)
     *
     * <p>일관된 응답 구조를 유지하면서 데이터는 null로 설정</p>
     *
     * @param links HATEOAS 링크 목록
     * @return ResponseEntity with 200 OK + null data
     */
    public ResponseEntity<ApiResponse<Void>> noContentWithLinks(List<ActionDto> links) {
        return ResponseEntity
                .ok()
                .body(ApiResponse.success(null, links));
    }
}
