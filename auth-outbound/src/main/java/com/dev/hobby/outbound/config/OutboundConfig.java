package com.dev.hobby.outbound.config;

import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.data.mongodb.config.EnableMongoAuditing;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

@Configuration
@ComponentScan(basePackages = "com.dev.hobby.outbound")
@EnableJpaRepositories(basePackages = "com.dev.hobby.outbound.jpa") // Spring Data JPA 사용 시
@EntityScan(basePackages = "com.dev.hobby.outbound.entity") // Entity 위치
@EnableMongoAuditing
@EnableMongoRepositories(
        basePackages = "com.dev.hobby.outbound.mongo"  // ← 실제 Repository 패키지 경로
)
public class OutboundConfig {
}
