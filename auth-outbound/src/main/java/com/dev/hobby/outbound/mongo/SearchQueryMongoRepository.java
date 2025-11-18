package com.dev.hobby.outbound.mongo;

import java.util.Optional;

import com.dev.hobby.outbound.document.SearchQueryDocument;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;


@Repository
public interface SearchQueryMongoRepository extends MongoRepository<SearchQueryDocument, String> {
    /**
     * queryId로 검색 조건 조회
     *
     * @param queryId 검색 쿼리 ID
     * @return 조회된 문서 (없으면 Optional.empty())
     */
    Optional<SearchQueryDocument> findByQueryId(String queryId);

    /**
     * queryId로 존재 여부 확인
     *
     * @param queryId 검색 쿼리 ID
     * @return 존재하면 true
     */
    boolean existsByQueryId(String queryId);

    /**
     * queryId로 삭제
     *
     * @param queryId 삭제할 검색 쿼리 ID
     */
    void deleteByQueryId(String queryId);
}
