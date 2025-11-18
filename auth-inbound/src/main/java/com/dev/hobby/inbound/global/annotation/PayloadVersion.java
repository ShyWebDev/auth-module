package com.dev.hobby.inbound.global.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target({ElementType.METHOD, ElementType.TYPE})  // TYPE 포함
@Retention(RetentionPolicy.RUNTIME)
public @interface PayloadVersion {
    String value() default "1.0.0";
}
