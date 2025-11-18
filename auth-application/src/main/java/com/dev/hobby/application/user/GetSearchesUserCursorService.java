package com.dev.hobby.application.user;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.dev.hobby.domain.usecase.CursorResult;
import com.dev.hobby.domain.model.SearchQuery;
import com.dev.hobby.domain.model.User;
import com.dev.hobby.domain.usecase.GetSearchUserCursorUseCase;
import com.dev.hobby.outbound.adapter.SearchQueryAdapter;
import com.dev.hobby.outbound.adapter.UserAdapter;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class GetSearchesUserCursorService implements GetSearchUserCursorUseCase {

    private final SearchQueryAdapter searchQueryAdapter;
    private final UserAdapter userAdapter;

    @Override
    public GetSearchesUserCursorResult getSearchesUserCursor(GetSearchesUserCursorCommand command) {

        // 검색 쿼리 조회 및 검증
        SearchQuery searchQuery = findAndValidateSearchQuery(command.queryId());

        // 검색 조건 추출
        Map<String, Object> searchParamsMap = searchQuery.getSearchParams();
        String role = extractRole(searchParamsMap);
        ZonedDateTime lastLoginDateTime = extractLastLoginDateTime(searchParamsMap);

        // Cursor 우선순위 결정
        String effectiveCursor = determineEffectiveCursor(command.cursor(), searchParamsMap);

        // Repository 에서 List<User> 조회 (size+1개)
        List<User> users = userAdapter.searchByCursor(
                role,
                lastLoginDateTime,
                effectiveCursor,
                command.size());

        // 도메인 레이어에서 CursorResult 생성
        CursorResult<User> cursorResult = buildCursorResult(users, command.size());

        // User → GetUserResult 변환
        List<GetUserResult> userResults = cursorResult.getContent().stream()
                .map(this::toGetUserResult)
                .collect(Collectors.toList());

        // GetSearchUserCursorResult 생성
        return new GetSearchesUserCursorResult(
                userResults,
                cursorResult.getNextCursor(),
                cursorResult.isHasNext(),
                cursorResult.getNumberOfElements(),
                ZonedDateTime.now()
        );
    }

    /**
     * List<User>로부터 CursorResult 생성
     */
    private CursorResult<User> buildCursorResult(List<User> users, int size) {
        boolean hasNext = users.size() > size;
        List<User> content = hasNext ? users.subList(0, size) : users;

        String nextCursor = null;
        if (hasNext && !content.isEmpty()) {
            User lastUser = content.get(content.size() - 1);
            Long sequenceId = userAdapter.getSequenceId(lastUser);
            if (sequenceId != null) {
                nextCursor = userAdapter.encodeCursor(sequenceId);
            }
        }

        return new CursorResult<>(content, nextCursor, hasNext, size);
    }

    /**
     * User 도메인 → GetUserResult DTO 변환
     */
    private GetUserResult toGetUserResult(User user) {
        return new GetUserResult(
                user.getUserUniqueId(),
                user.getEmail(),
                user.getRole(),
                user.getCreateDateTime(),
                user.getEditDateTime()
        );
    }

    private SearchQuery findAndValidateSearchQuery(String queryId) {
        SearchQuery searchQuery = searchQueryAdapter.findByQueryId(queryId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "검색 쿼리를 찾을 수 없습니다: " + queryId));

        if (searchQuery.isExpired()) {
            throw new IllegalStateException(
                    String.format("만료된 검색 쿼리입니다. (만료: %s)",
                                  searchQuery.getExpiresDateTime()));
        }

        return searchQuery;
    }


    private String extractRole(Map<String, Object> searchParamsMap) {
        if (!searchParamsMap.containsKey("role")) {
            return null;
        }
        String role = (String) searchParamsMap.get("role");
        return (role != null && !role.isBlank()) ? role : null;
    }

    private ZonedDateTime extractLastLoginDateTime(Map<String, Object> searchParamsMap) {
        if (!searchParamsMap.containsKey("lastLoginDateTime")) {
            return null;
        }
        String dateStr = (String) searchParamsMap.get("lastLoginDateTime");
        if (dateStr == null || dateStr.isBlank()) {
            return null;
        }
        try {
            return ZonedDateTime.parse(dateStr);
        } catch (Exception e) {
            log.warn("lastLoginDateTime 파싱 실패: {}", dateStr, e);
            return null;
        }
    }

    private String determineEffectiveCursor(String requestCursor, Map<String, Object> searchParamsMap) {
        if (requestCursor != null && !requestCursor.isBlank()) {
            return requestCursor;
        }
        if (searchParamsMap.containsKey("cursor")) {
            String savedCursor = (String) searchParamsMap.get("cursor");
            if (savedCursor != null && !savedCursor.isBlank()) {
                return savedCursor;
            }
        }
        return "";
    }
}
