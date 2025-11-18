package com.dev.hobby.inbound.global.config;

import java.util.List;
import java.util.Locale;

import lombok.NonNull;

import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

public class HybridLocaleResolver extends AcceptHeaderLocaleResolver {

    /**
     * 기본 생성자.
     * <p>
     * 기본 로케일을 한국어(ko)로 설정하고, 지원 언어를 ko, en, ja로 설정합니다.
     */
    public HybridLocaleResolver() {
        super();
        setDefaultLocale(Locale.KOREAN);
        setSupportedLocales(List.of(
                new Locale("ko"),
                new Locale("en"),
                new Locale("ja")
                                   ));
    }

    /**
     * 지원 언어 목록을 설정합니다.
     * <p>
     * 요청의 {@code Accept-Language} 헤더가 지원 언어 목록에 없으면
     * 기본 로케일을 반환합니다.
     *
     * @param locales 지원 언어 목록
     */
    @Override
    public void setSupportedLocales(@NonNull List<Locale> locales) {
        super.setSupportedLocales(locales);
    }

    /**
     * 기본 로케일을 설정합니다.
     * <p>
     * {@code Accept-Language} 헤더가 없거나 지원하지 않는 언어인 경우
     * 이 로케일을 반환합니다.
     *
     * @param defaultLocale 기본 로케일
     */
    @Override
    public void setDefaultLocale(@NonNull Locale defaultLocale) {
        super.setDefaultLocale(defaultLocale);
    }
}
