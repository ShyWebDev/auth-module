package com.dev.hobby.inbound.global.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@ComponentScan(basePackages = "com.dev.hobby.inbound.rest")
public class ControllerConfig {
}
