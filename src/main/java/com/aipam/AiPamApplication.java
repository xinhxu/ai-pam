package com.aipam;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AiPamApplication {
    public static void main(String[] args) {
        SpringApplication.run(AiPamApplication.class, args);
    }
}
