package com.dev.hobby.inbound;

import com.dev.hobby.application.config.ServiceConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

@SpringBootApplication
@Import(value = {ServiceConfig.class})
public class InboundApplication {
    public static void main(String[] args) {
        SpringApplication.run(InboundApplication.class, args);
    }
}
