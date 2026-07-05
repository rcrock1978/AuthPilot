package com.authpilot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@ComponentScan(basePackages = "com.authpilot")
@EntityScan(basePackages = "com.authpilot")
@EnableJpaRepositories(basePackages = "com.authpilot")
public class AuthPilotApplication {
    public static void main(String[] args) {
        SpringApplication.run(AuthPilotApplication.class, args);
    }
}
