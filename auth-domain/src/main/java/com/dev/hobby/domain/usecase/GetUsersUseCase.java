package com.dev.hobby.domain.usecase;

import java.time.ZonedDateTime;
import java.util.List;

public interface GetUsersUseCase {

    record GetUsersCommand(
            int page,
            int size,
            String role,
            ZonedDateTime lastLoginDateTime,
            String clientIp
    ) {
    }

    /**
     * UserSummary - UseCase에 속한 독립적인 Record
     * 외부 의존성 없음
     */
    record GetUserResult(
            String userUniqueId,
            String email,
            String role,
            ZonedDateTime createDateTime,
            ZonedDateTime editDateTime
    ) {
    }

    record PageResult<GetUserResult>(
            int page,
            int size,
            long totalElements,
            int totalPages,
            int numberOfElements,
            List<GetUserResult> content
    ){
        /**
         * PageResult 생성자
         *
         * @param content       현재 페이지 데이터 (null이면 빈 리스트로 초기화)
         * @param page          현재 페이지 번호 (0부터 시작)
         * @param size          페이지 크기
         * @param totalElements 전체 요소 수
         */
        public PageResult(int page, int size, long totalElements,List<GetUserResult> content) {
            this(
                    page,
                    size,
                    totalElements,
                    size > 0 ? (int) Math.ceil((double) totalElements / size) : 0,
                    content != null ? content.size() : 0,
                    content != null ? content : List.of()
                );
        }

        /**
         * 빈 결과 생성 (팩토리 메서드)
         *
         * @param page 페이지 번호
         * @param size 페이지 크기
         * @return 빈 PageResult
         */
        public static <T> PageResult<T> empty(int page, int size) {
            return new PageResult<>(page, size, 0, List.of());
        }

        /**
         * 결과가 비어있는지 확인
         *
         * @return 데이터가 없으면 true
         */
        public boolean isEmpty() {
            return content.isEmpty();
        }

        /**
         * 다음 페이지가 있는지 확인
         *
         * @return 다음 페이지가 존재하면 true
         */
        public boolean hasNext() {
            return page < totalPages - 1;
        }
    }
}