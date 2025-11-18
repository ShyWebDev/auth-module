package com.dev.hobby.application.validator;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

import com.dev.hobby.domain.exception.GlobalRuntimeException;
import com.dev.hobby.domain.validation.EmailValidation;
import org.springframework.stereotype.Component;

@Component
public class EmailValidatorImpl implements EmailValidation {
    // ========== RFC 5321 ==========

    /**
     * 전체 이메일 주소 최소 길이 (실용적 제약)
     * 예: a@b.c (5자)
     */
    private static final int MIN_LENGTH = 5;

    /**
     * 전체 이메일 주소 최대 길이
     * RFC 5321 §4.5.3.1.3: 최대 254 옥텟
     */
    private static final int MAX_LENGTH = 254;

    /**
     * 로컬 파트(@앞부분) 최대 길이
     * RFC 5321 §4.5.3.1.1: 최대 64 옥텟
     */
    private static final int LOCAL_PART_MAX_LENGTH = 64;

    /**
     * 도메인 파트(@뒷부분) 최대 길이
     * RFC 5321 §4.5.3.1.2: 최대 253 옥텟
     */
    private static final int DOMAIN_PART_MAX_LENGTH = 253;

    /**
     * 도메인 라벨(레벨) 최대 길이
     * RFC 1035 §2.3.4: 각 라벨은 최대 63 옥텟
     */
    private static final int DOMAIN_LABEL_MAX_LENGTH = 63;

    /**
     * 최상위 도메인(TLD) 최소 길이
     * IANA 정책: 최소 2자 (.com, .kr, .io 등)
     */
    private static final int TLD_MIN_LENGTH = 2;

    /**
     * RFC 5322 간소화 패턴
     */
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9][A-Za-z0-9._%-]*[A-Za-z0-9]@" +
            "[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?" +
            "(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)*" +
            "\\.[A-Za-z]{2,}$"
                                                                );

    /**
     * 로컬 파트 단일 문자 허용 패턴
     * RFC 5322: 1자 이메일도 유효 (예: a@example.com)
     */
    private static final Pattern SINGLE_CHAR_LOCAL = Pattern.compile("^[A-Za-z0-9]@");

    /**
     * 연속된 점(.) 검증 패턴
     * RFC 5322 §3.2.3: 연속 점 불허 (user..name@example.com ✗)
     */
    private static final Pattern CONSECUTIVE_DOTS = Pattern.compile("\\.{2,}");

    /**
     * 로컬 파트 시작/끝 점(.) 검증 패턴
     * RFC 5322 §3.2.3: 시작/끝 점 불허 (.user@, user.@ ✗)
     */
    private static final Pattern LOCAL_DOT_START_END = Pattern.compile("^\\.|\\.$");

    /**
     * 도메인 라벨 하이픈 검증 패턴
     * RFC 952, RFC 1123: 하이픈은 시작/끝에 올 수 없음
     * 예: -example.com ✗, example-.com ✗
     */
    private static final Pattern DOMAIN_LABEL_HYPHEN = Pattern.compile("(^-)|(-$)|(-\\.)|(\\.--)");


    // ========== 구현 메서드 ==========

    @Override
    public void validate(String email) {
        // 1. 필수 값 검증
        if (email == null || email.isBlank()) {
            throw new GlobalRuntimeException("validation.common.email.required");
        }

        // 2. 전체 길이 검증
        if (email.length() < MIN_LENGTH || email.length() > MAX_LENGTH) {
            Map<String,Object> map = new HashMap<>();
            map.put("min", MIN_LENGTH);
            map.put("max", MAX_LENGTH);

            throw new GlobalRuntimeException("validation.common.email.size", map);
        }

        // 3. @ 기호 검증
        int atIndex = email.lastIndexOf('@');
        if (atIndex == -1 || atIndex == 0 || atIndex == email.length() - 1) {
            throw new GlobalRuntimeException("validation.common.email.format");
        }

        // 4. 로컬 파트 / 도메인 분리
        String localPart = email.substring(0, atIndex);
        String domainPart = email.substring(atIndex + 1);

        // 5. 로컬 파트 검증
        validateLocalPart(localPart);

        // 6. 도메인 파트 검증
        validateDomainPart(domainPart);

        // 7. 전체 형식 검증 (단일 문자 로컬 파트 또는 일반 패턴)
        if (!SINGLE_CHAR_LOCAL.matcher(email).find() &&
            !EMAIL_PATTERN.matcher(email).matches()) {
            throw new GlobalRuntimeException("validation.common.email.format");
        }
    }

    /**
     * 로컬 파트(@앞부분) 검증
     *
     * @param localPart 로컬 파트 문자열
     */
    private void validateLocalPart(String localPart) {
        // 1. 길이 검증
        if (localPart.isEmpty()) {
            throw new GlobalRuntimeException("validation.common.email.format");
        }

        if (localPart.length() > LOCAL_PART_MAX_LENGTH) {
            Map<String,Object> map = new HashMap<>();
            map.put("max", LOCAL_PART_MAX_LENGTH);
            throw new GlobalRuntimeException("validation.email.localpart.length", map);
        }

        // 2. 시작/끝 점(.) 검증
        if (LOCAL_DOT_START_END.matcher(localPart).find()) {
            throw new GlobalRuntimeException("validation.email.localpart.dot.position");
        }

        // 3. 연속 점(.) 검증
        if (CONSECUTIVE_DOTS.matcher(localPart).find()) {
            throw new GlobalRuntimeException("validation.email.consecutive.dots");
        }
    }

    /**
     * 도메인 파트(@뒷부분) 검증
     *
     * @param domainPart 도메인 파트 문자열
     */
    private void validateDomainPart(String domainPart) {
        // 1. 길이 검증
        if (domainPart.isEmpty()) {
            throw new GlobalRuntimeException("validation.common.email.format");
        }

        if (domainPart.length() > DOMAIN_PART_MAX_LENGTH) {
            Map<String,Object> map = new HashMap<>();
            map.put("max", DOMAIN_PART_MAX_LENGTH);
            throw new GlobalRuntimeException("validation.email.domain.length");
        }

        // 2. 도메인 라벨 검증
        String[] labels = domainPart.split("\\.");

        if (labels.length < 2) {
            throw new GlobalRuntimeException("validation.email.domain.format");
        }

        for (int i = 0; i < labels.length; i++) {
            String label = labels[i];

            // 2-1. 라벨 길이 검증
            if (label.isEmpty() || label.length() > DOMAIN_LABEL_MAX_LENGTH) {
                Map<String,Object> map = new HashMap<>();
                map.put("max", DOMAIN_LABEL_MAX_LENGTH);
                throw new GlobalRuntimeException("validation.email.domain.label.length");
            }

            // 2-2. 하이픈 위치 검증 (시작/끝 불가)
            if (label.startsWith("-") || label.endsWith("-")) {
                throw new GlobalRuntimeException("validation.email.domain.label.hyphen");
            }

            // 2-3. TLD (최상위 도메인) 검증
            if (i == labels.length - 1) {
                if (label.length() < TLD_MIN_LENGTH) {
                    Map<String,Object> map = new HashMap<>();
                    map.put("min", DOMAIN_PART_MAX_LENGTH);
                    throw new GlobalRuntimeException("validation.email.domain.tld.length");
                }

                // TLD는 숫자로 시작할 수 없음 (ICANN 정책)
                if (Character.isDigit(label.charAt(0))) {
                    throw new GlobalRuntimeException("validation.email.domain.tld.format");
                }
            }
        }

        // 3. 연속 점(.) 검증
        if (CONSECUTIVE_DOTS.matcher(domainPart).find()) {
            throw new GlobalRuntimeException("validation.email.consecutive.dots");
        }

        // 4. 도메인 하이픈 패턴 검증
        if (DOMAIN_LABEL_HYPHEN.matcher(domainPart).find()) {
            throw new GlobalRuntimeException("validation.email.domain.label.hyphen");
        }
    }
}
