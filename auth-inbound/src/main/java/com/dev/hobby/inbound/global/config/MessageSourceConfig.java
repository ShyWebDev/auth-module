package com.dev.hobby.inbound.global.config;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

import lombok.extern.slf4j.Slf4j;

import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * MessageSource 및 국제화(i18n) 설정
 *
 * <p>다국어 메시지 관리 및 Locale 처리</p>
 * <ul>
 *   <li>MessageSource: messages.properties 기반</li>
 *   <li>LocaleResolver: 쿠키 기반 Locale 저장</li>
 *   <li>LocaleChangeInterceptor: ?lang=ko 파라미터로 언어 변경</li>
 * </ul>
 */
@Configuration
@Slf4j
public class MessageSourceConfig implements WebMvcConfigurer {

    /**
     * MessageSource 빈 생성
     *
     * <p>messages.properties, messages_en.properties 등을 로드</p>
     *
     * @return ResourceBundleMessageSource
     */
    @Bean
    public MessageSource messageSource() {
        ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename("messages");
        messageSource.setDefaultEncoding(StandardCharsets.UTF_8.name());
        messageSource.setFallbackToSystemLocale(false);
        messageSource.setDefaultLocale(Locale.KOREAN);
        //messageSource.setCacheSeconds(3600);
        messageSource.setCacheSeconds(-1);

        log.info("MessageSource initialized - basename: messages, encoding: UTF-8, " +
                 "defaultLocale: {}, cacheSeconds: {}",
                 Locale.KOREAN, 3600);

        return messageSource;
    }

    /**
     * LocaleResolver 빈 생성
     *
     * <p>쿠키 기반 Locale 저장 (쿠키명: lang, 유효기간: 1일)</p>
     *
     * @return CookieLocaleResolver
     */
    @Bean
    public LocaleResolver localeResolver() {
        return new HybridLocaleResolver();
    }
}