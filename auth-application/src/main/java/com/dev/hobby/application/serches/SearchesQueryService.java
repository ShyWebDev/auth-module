package com.dev.hobby.application.serches;



import java.time.ZonedDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import com.dev.hobby.domain.model.SearchQuery;
import com.dev.hobby.domain.usecase.CreateSearchesUserCursorUseCase;
import com.dev.hobby.outbound.adapter.SearchQueryAdapter;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SearchesQueryService {

    private final SearchQueryAdapter searchQueryAdapter;

    // 검색 조건 만료 시간 (1시간)
    private static final int EXPIRATION_HOURS = 1;

    public CreateSearchesUserCursorUseCase.CreateSearchesUserCursorResult createSearchUserCursor(CreateSearchesUserCursorUseCase.CreateSearchesUserCursorCommand command) {
        // 1. Command → Map 변환
        Map<String, Object> searchParams = new HashMap<>();
        // 검색 조건 저장 (null이 아닐 때만)
        if (command.role() != null && !command.role().isBlank()) {
            searchParams.put("role", command.role());
        }

        if (command.lastLoginDateTime() != null) {
            searchParams.put("lastLoginDateTime", command.lastLoginDateTime().toString());
        }

        // clientIp 저장 (보안/로깅용)
        if (command.clientIp() != null) {
            searchParams.put("clientIp", command.clientIp());
        }

        SearchQuery searchQuery = SearchQuery.builder()
                .queryId(UUID.randomUUID().toString())
                .searchParams(searchParams)
                .expiresDateTime(ZonedDateTime.now().plusHours(EXPIRATION_HOURS))
                .build();

        SearchQuery saved = searchQueryAdapter.save(searchQuery);

        return new CreateSearchesUserCursorUseCase.CreateSearchesUserCursorResult(
                saved.getQueryId(),
                saved.getExpiresDateTime(),
                saved.getExpiresDateTime()
        );
    }

}
