package com.dev.hobby.application.config;

import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@ComponentScan(basePackages = {"com.dev.hobby.application",
"com.dev.hobby.outbound"})
public class ServiceConfig {
}
