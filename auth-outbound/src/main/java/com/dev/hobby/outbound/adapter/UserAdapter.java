package com.dev.hobby.outbound.adapter;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.dev.hobby.domain.model.User;
import com.dev.hobby.outbound.entity.UserEntity;
import com.dev.hobby.outbound.jpa.UserJpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;


@Repository
@RequiredArgsConstructor
@Slf4j
public class UserAdapter {

    private final UserJpaRepository repository;
    private final EntityManager entityManager;

    //@Override
    @Transactional
    public User save(User user) {
        UserEntity entity = UserEntity.builder()
                .userUniqueId(user.getUserUniqueId())
                .email(user.getEmail())
                .password(user.getPassword())
                .role(user.getRole())
                .build();
        UserEntity saved = repository.save(entity);

        return toDomain(saved);
    }

    //@Override
    @Transactional
    public List<User> saveAll(List<User> users) {
        List<UserEntity> entities = users.stream()
                .map(this::toEntity)
                .toList();

        List<UserEntity> savedEntities = repository.saveAll(entities);

        return savedEntities.stream()
                .map(this::toDomain)
                .toList();
    }

    //@Override
    @Transactional(readOnly = true)
    public Optional<User> findById(String userUniqueId) {
        Optional<UserEntity> optionalEntity = repository.findByUserUniqueId(userUniqueId);

        if (optionalEntity.isPresent()) {
            UserEntity entity = optionalEntity.get();
            User domain = toDomain(entity);
            return Optional.of(domain);
        }

        return Optional.empty();
    }

    //@Override
    @Transactional(readOnly = true)
    public Optional<User> findByEmail(String email) {
        Optional<UserEntity> optionalEntity = repository.findByEmail(email);

        if (optionalEntity.isPresent()) {
            UserEntity entity = optionalEntity.get();
            User domain = toDomain(entity);
            return Optional.of(domain);
        }

        return Optional.empty();
    }

    //@Override
    @Transactional(readOnly = true)
    public Set<String> findEmailByEmailIn(Set<String> emails) {
        if (emails == null || emails.isEmpty()) {
            return Set.of();
        }

        return repository.findEmailsByEmailIn(emails);
    }

    //@Override
    public List<User> searchByCursor(
            String role,
            ZonedDateTime lastLoginDateTime,
            String cursor,
            int size) {

        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<UserEntity> query = cb.createQuery(UserEntity.class);
        Root<UserEntity> root = query.from(UserEntity.class);

        List<Predicate> predicates = new ArrayList<>();

        // 1. Cursor 조건 (sequenceId > decodedCursor)
        if (cursor != null && !cursor.isEmpty()) {
            try {
                Long sequenceId = decodeCursor(cursor);
                predicates.add(cb.greaterThan(root.get("sequenceId"), sequenceId));
            } catch (Exception e) {
                throw new IllegalArgumentException("잘못된 커서 형식입니다: " + cursor);
            }
        }

        // 2. 동적 검색 조건 추가
        addSearchConditions(cb, root, predicates, role, lastLoginDateTime);

        // 3. 쿼리 구성 (sequenceId 오름차순)
        query.where(predicates.toArray(new Predicate[0]))
                .orderBy(cb.asc(root.get("sequenceId")));

        // 4. size+1개 조회 (hasNext 판단용)
        List<UserEntity> entities = entityManager.createQuery(query)
                .setMaxResults(size + 1)
                .getResultList();

        // 5. User 도메인으로 변환
        return entities.stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    //@Override
    public List<User> searchByPaging(
            String role,
            ZonedDateTime lastLoginDateTime,
            int page,
            int size) {

        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<UserEntity> query = cb.createQuery(UserEntity.class);
        Root<UserEntity> root = query.from(UserEntity.class);

        List<Predicate> predicates = new ArrayList<>();
        addSearchConditions(cb, root, predicates, role, lastLoginDateTime);

        // createDateTime 내림차순 정렬
        query.where(predicates.toArray(new Predicate[0]))
                .orderBy(cb.desc(root.get("createDateTime")));

        // 페이징 적용
        List<UserEntity> entities = entityManager.createQuery(query)
                .setFirstResult(page * size)
                .setMaxResults(size)
                .getResultList();

        return entities.stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    //@Override
    public long countBySearchConditions(
            String role,
            ZonedDateTime lastLoginDateTime) {

        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Long> cq = cb.createQuery(Long.class);
        Root<UserEntity> root = cq.from(UserEntity.class);

        List<Predicate> predicates = new ArrayList<>();

        // 1. 검색 조건 추가 (검색 메서드와 동일한 조건)
        addSearchConditions(cb, root, predicates, role, lastLoginDateTime);

        // 2. COUNT 쿼리 생성
        cq.select(cb.count(root));
        cq.where(predicates.toArray(new Predicate[0]));

        // 3. 실행
        Long count = entityManager.createQuery(cq).getSingleResult();
        return count != null ? count : 0L;
    }


    //@Override
    public Long getSequenceId(User user) {
        if (user == null || user.getSequenceId() == null) {
            return null;
        }

        Optional<UserEntity> entity = repository.findById(user.getSequenceId());
        return entity.map(UserEntity::getSequenceId).orElse(null);
    }

    //@Override
    public String encodeCursor(Long sequenceId) {
        if (sequenceId == null) {
            return null;
        }

        try {
            String encoded = Base64.getEncoder()
                    .encodeToString(sequenceId.toString().getBytes());
            return encoded;
        } catch (Exception e) {
            return null;
        }
    }

    //@Override
    public Long decodeCursor(String cursor) {
        if (cursor == null || cursor.isEmpty()) {
            return null;
        }

        try {
            byte[] decoded = Base64.getDecoder().decode(cursor);
            Long sequenceId = Long.parseLong(new String(decoded));
            return sequenceId;
        } catch (Exception e) {
            throw new IllegalArgumentException("잘못된 커서 형식입니다: " + cursor, e);
        }
    }

    /**
     * 동적 검색 조건 추가
     *
     *
     * @param cb CriteriaBuilder
     * @param root Root entity
     * @param predicates Predicate 리스트 (mutable)
     * @param role 역할 필터
     * @param lastLoginDateTime 최근 로그인 시간 필터
     */
    private void addSearchConditions(
            CriteriaBuilder cb,
            Root<UserEntity> root,
            List<Predicate> predicates,
            String role,
            ZonedDateTime lastLoginDateTime) {

        // role 필터 (정확히 일치)
        if (role != null && !role.isBlank()) {
            predicates.add(cb.equal(root.get("role"), role));
        }

        // lastLoginDateTime 필터 (이후 데이터만 조회)
        if (lastLoginDateTime != null) {
            predicates.add(cb.greaterThanOrEqualTo(
                    root.get("lastLoginDateTime"),
                    lastLoginDateTime));
        }
    }

    /**
     * Domain User → Persistence UserEntity 변환
     *
     * @param user Domain User
     * @return UserEntity
     */
    private UserEntity toEntity(User user) {
        return UserEntity.builder()
                .userUniqueId(user.getUserUniqueId())
                .email(user.getEmail())
                .password(user.getPassword())
                .role(user.getRole())
                .emailVerified(user.isEmailVerified())
                .createDateTime(user.getCreateDateTime())
                .editDateTime(user.getEditDateTime())
                .build();
    }

    /**
     * Persistence UserEntity → Domain User 변환
     *
     * @param entity UserEntity
     * @return Domain User
     */
    private User toDomain(UserEntity entity) {
        return User.builder()
                .sequenceId(entity.getSequenceId())
                .userUniqueId(entity.getUserUniqueId())
                .email(entity.getEmail())
                .password(entity.getPassword())
                .role(entity.getRole())
                .emailVerified(entity.isEmailVerified())
                .createDateTime(entity.getCreateDateTime())
                .editDateTime(entity.getEditDateTime())
                .build();
    }
}
