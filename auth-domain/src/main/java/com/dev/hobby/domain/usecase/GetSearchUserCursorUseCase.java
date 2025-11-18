package com.dev.hobby.domain.usecase;

import java.time.ZonedDateTime;
import java.util.List;

public interface GetSearchUserCursorUseCase {

    /**
     * Cursor 기반 검색 결과 조회
     *
     * @param command 검색 명령
     * @return 검색 결과
     */
    GetSearchesUserCursorResult getSearchesUserCursor(GetSearchesUserCursorCommand command);

    /**
     * 검색 명령
     *
     * @param queryId 검색 쿼리 ID (MongoDB에 저장된 검색 조건 식별자)
     * @param cursor 페이징 커서 (null이면 첫 페이지)
     * @param size 페이지 크기 (1-100)
     * @param clientIp 요청 클라이언트 IP (보안 감사용)
     */
    record GetSearchesUserCursorCommand(
            String queryId,
            String cursor,
            int size,
            String clientIp
    ) {
    }

    /**
     * 검색 결과
     *
     * @param users 조회된 사용자 목록 (UseCase 전용 DTO)
     * @param nextCursor 다음 페이지 커서
     * @param hasNext 다음 페이지 존재 여부
     * @param totalCount 현재 페이지 조회 개수
     * @param queriedAt 조회 시각
     */
    record GetSearchesUserCursorResult(
            List<GetUserResult> users,
            String nextCursor,
            boolean hasNext,
            int totalCount,
            ZonedDateTime queriedAt
    ) {
        /**
         * 빈 결과 생성
         */
        public static GetSearchesUserCursorResult empty() {
            return new GetSearchesUserCursorResult(
                    List.of(),
                    null,
                    false,
                    0,
                    ZonedDateTime.now()
            );
        }

        /**
         * 결과가 비어있는지 확인
         */
        public boolean isEmpty() {
            return users.isEmpty();
        }

        /**
         * 마지막 페이지인지 확인
         */
        public boolean isLast() {
            return !hasNext;
        }
    }

    /**
     * 사용자 정보 (UseCase 전용 DTO)
     *
     * @param userUniqueId 사용자 고유 ID
     * @param email 이메일
     * @param role 역할
     * @param createDateTime 생성일시
     * @param editDateTime 수정일시
     */
    record GetUserResult(
            String userUniqueId,
            String email,
            String role,
            ZonedDateTime createDateTime,
            ZonedDateTime editDateTime
    ) {}
}