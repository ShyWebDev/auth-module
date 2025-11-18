package com.dev.hobby.outbound.token.document;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.DynamicUpdate;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "refresh_tokens")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
public class RefreshTokenDocument {
    @Id
    private String id; // MongoDB ObjectId

    @Indexed
    private String userUniqueId;

    @Indexed(unique = true)
    private String token;

    //TTL 인덱스: 이 시간이 지나면 자동 삭제!
    @Indexed(expireAfterSeconds = 0)
    private Date expiresDate;

    private Date createDate;

    private String clientIp;

    /**
     * 만료 시간을 ZonedDateTime으로 반환
     */
    public ZonedDateTime getExpiresDateTime() {
        if (expiresDate == null) {
            return null;
        }
        return expiresDate.toInstant()
                .atZone(ZoneId.of("Asia/Seoul"));
    }

    /**
     * 생성 시간을 ZonedDateTime으로 반환
     */
    public ZonedDateTime getCreateDateTime() {
        if (createDate == null) {
            return null;
        }
        return createDate.toInstant()
                .atZone(ZoneId.of("Asia/Seoul"));
    }
}
