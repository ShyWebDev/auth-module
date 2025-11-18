package com.dev.hobby.outbound.adapter;

import java.util.Date;
import java.util.HashMap;
import java.util.Optional;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.dev.hobby.domain.model.SearchQuery;
import com.dev.hobby.outbound.document.SearchQueryDocument;
import com.dev.hobby.outbound.mongo.SearchQueryMongoRepository;
import org.springframework.stereotype.Component;

/**
 * SearchQuery Repository Adapter
 * - 도메인 Repository 인터페이스 구현
 * - MongoDB Document ↔ 도메인 모델 변환
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SearchQueryAdapter{

    private final SearchQueryMongoRepository searchQueryMongoRepository;

    public SearchQuery save(SearchQuery searchQuery) {
        SearchQueryDocument document = SearchQueryDocument.builder()
                .queryId(searchQuery.getQueryId())
                .searchParams(new HashMap<>(searchQuery.getSearchParams()))
                .expiresDate(Date.from(searchQuery.getExpiresDateTime().toInstant()))
                .clientIp(searchQuery.getClientIp())  // 새로 추가
                .build();

        SearchQueryDocument saved = searchQueryMongoRepository.save(document);
        return toDomain(saved);
    }

    public Optional<SearchQuery> findByQueryId(String queryId) {
        Optional<SearchQueryDocument> documentOpt = searchQueryMongoRepository.findByQueryId(queryId);

        if (documentOpt.isEmpty()) {
            return Optional.empty();
        }

        SearchQueryDocument document = documentOpt.get();
        SearchQuery searchQuery = toDomain(document);
        return Optional.of(searchQuery);
    }

    public void deleteById(String queryId) {
        searchQueryMongoRepository.deleteByQueryId(queryId);
    }

    public boolean existsById(String queryId) {
        boolean exists = searchQueryMongoRepository.existsByQueryId(queryId);
        return exists;
    }


    /**
     * SearchUserQueryDocument → SearchQuery 도메인 변환
     *
     * @param document SearchUserQueryDocument
     * @return SearchQuery 도메인
     */
    private SearchQuery toDomain(SearchQueryDocument document) {
        if (document == null) {
            return null;
        }

        return SearchQuery.builder()
                .id(document.getId())
                .queryId(document.getQueryId())
                .searchParams(document.getSearchParams())
                .expiresDateTime(document.getExpiresDateTime())
                .createDateTime(document.getCreateDateTime())
                .clientIp(document.getClientIp())
                .build();
    }
}
