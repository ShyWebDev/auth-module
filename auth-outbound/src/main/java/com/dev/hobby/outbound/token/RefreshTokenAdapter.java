package com.dev.hobby.outbound.token;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.dev.hobby.domain.auth.model.RefreshToken;
import com.dev.hobby.outbound.token.document.RefreshTokenDocument;
import com.dev.hobby.outbound.token.mogo.RefreshTokenMongoRepository;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
@Slf4j
public class RefreshTokenAdapter {
    private final RefreshTokenMongoRepository repository;


    public RefreshToken save(RefreshToken refreshToken) {
        RefreshTokenDocument document = RefreshTokenDocument.builder()
                .userUniqueId(refreshToken.getUserUniqueId())
                .token(refreshToken.getToken())
                .expiresDate(Date.from(refreshToken.getExpiresDatetime().toInstant()))
                .clientIp(refreshToken.getClientIp())  // 새로 추가
                .build();

        RefreshTokenDocument saved = repository.save(document);
        return toDomain(saved);
    }

    public Optional<RefreshToken> findByToken(String refreshToken) {
        return null;
    }


    public List<RefreshToken> findByUserUniqueId(String userUniqueId) {
        return null;
    }


    public boolean deleteByToken(String token) {
        return false;
    }

    /**
     * RefreshTokenDocument → RefreshToken 도메인 변환
     *
     * @param document SearchUserQueryDocument
     * @return RefreshToken 도메인
     */
    private RefreshToken toDomain(RefreshTokenDocument document) {
        if (document == null) {
            return null;
        }

        return RefreshToken.builder()
                .token(document.getToken())
                .userUniqueId(document.getUserUniqueId())
                .expiresDatetime(document.getExpiresDateTime())
                .clientIp(document.getClientIp())
                .build();
    }
}
