package com.dev.hobby.inbound.global.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.dev.hobby.inbound.global.util.MessageSourceAccessor;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger/OpenAPI 설정
 * <p>
 * SpringDoc 을 사용한 API 문서 자동 생성 구성:
 * <ul>
 *   <li>API 기본 정보 설정 (제목, 버전, 설명)</li>
 *   <li>다국어 지원을 위한 Accept-Language 헤더 자동 추가</li>
 *   <li>공통 파라미터 및 스키마 정의</li>
 * </ul>
 * </p>
 */
@Configuration
@RequiredArgsConstructor
@Slf4j
public class SwaggerConfig {

    private static final String ACCEPT_LANGUAGE_HEADER = "Accept-Language";

    private final MessageSourceAccessor messageAccessor;


    /**
     * OpenAPI 전역 설정 커스터마이저
     * <p>
     * API 문서의 기본 정보와 공통 컴포넌트를 설정합니다:
     * <ul>
     *   <li>API 제목, 버전, 설명 (MessageSource 에서 로드)</li>
     *   <li>공통 파라미터 (Accept-Language)</li>
     * </ul>
     * </p>
     *
     * @return OpenAPI 커스터마이저
     */
    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .components(new Components()
                                    .addParameters(ACCEPT_LANGUAGE_HEADER, createAcceptLanguageParameter()));
    }

    /**
     * 각 API Operation 에 대한 커스터마이저
     * <p>
     * 모든 엔드포인트에 Accept-Language 헤더를 자동으로 추가합니다.
     * 중복 추가를 방지하기 위해 기존 파라미터를 먼저 확인합니다.
     * </p>
     *
     * @return Operation 커스터마이저
     */
    @Bean
    public OperationCustomizer operationCustomizer() {
        return (operation, handlerMethod) -> {
            // ✅ 요청 시점의 로케일로 동적 메시지 로드
            log.debug("[Swagger] Customizing operation: {} with locale: {}",
                      operation.getOperationId(), messageAccessor.getCurrentLocale());

            // Summary 다국어 처리
            String summary = operation.getSummary();
            if (summary != null && messageAccessor.hasMessage(summary)) {
                operation.setSummary(messageAccessor.getMessage(summary));
            }

            // Description 다국어 처리
            String description = operation.getDescription();
            if (description != null && messageAccessor.hasMessage(description)) {
                operation.setDescription(messageAccessor.getMessage(description));
            }

            return operation;
        };
    }
    /**
     * OpenAPI Info 커스터마이저 - API 메타데이터 동적 생성.
     * <p>
     * {@code /api-docs} 요청 시 API 제목, 설명, 버전을 동적으로 설정합니다.
     *
     * @return OpenApiCustomizer Bean
     */
    @Bean
    public org.springdoc.core.customizers.OpenApiCustomizer openApiCustomizer() {
        return openApi -> {
            String title = messageAccessor.getMessage("swagger.api.title");
            String description = messageAccessor.getMessage("swagger.api.description");
            String version = messageAccessor.getMessage("swagger.api.version");

            log.debug("[Swagger] Customizing OpenAPI info with locale: {}",
                      messageAccessor.getCurrentLocale());

            openApi.setInfo(new Info()
                                    .title(title)
                                    .version(version)
                                    .description(description));
        };
    }

    /**
     * Accept-Language 공통 파라미터 생성.
     * <p>
     * 모든 API에 Accept-Language 헤더 파라미터를 추가합니다.
     * <p>
     * @return Accept-Language 파라미터 정의
     */
    private Parameter createAcceptLanguageParameter() {
        return new Parameter()
                .in("header")
                .name(ACCEPT_LANGUAGE_HEADER)
                .description("Response language")
                .required(false)
                .schema(new StringSchema()
                                ._enum(java.util.List.of("ko", "en", "ja"))
                                ._default("ko"));
    }
}
