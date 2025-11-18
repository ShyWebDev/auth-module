package com.dev.hobby.outbound.jpa;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.dev.hobby.outbound.entity.UserEntity;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserJpaRepository extends JpaRepository<UserEntity, Long> {
    /**
     * 이메일로 조회
     */
    Optional<UserEntity> findByEmail(String email);
    Optional<UserEntity> findByUserUniqueId(String userUniqueId);

    @Query("SELECT u.email FROM UserEntity u WHERE u.email IN :emails")
    Set<String> findEmailsByEmailIn(@Param("emails") Collection<String> emails);
    /**
     * 이메일 존재 여부
     */
    boolean existsByEmail(String email);

    /**
     * 커서 기반 페이징 - 첫 페이지 (검색 조건 포함)
     */
    @Query("""
            SELECT u FROM UserEntity u 
            ORDER BY u.userUniqueId ASC
            """)
    Slice<UserEntity> findFirstPageWithConditions(PageRequest pageRequest);

    /**
     * 커서 기반 페이징 - 다음 페이지 (검색 조건 포함)
     */
    @Query("""
            SELECT u FROM UserEntity u 
            WHERE u.userUniqueId > :cursorId 
            ORDER BY u.userUniqueId ASC
            """)
    Slice<UserEntity> findByCursorWithConditions(@Param("cursorId") String cursorId, PageRequest pageRequest);
}
