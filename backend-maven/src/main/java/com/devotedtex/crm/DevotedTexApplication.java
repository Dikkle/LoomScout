package com.devotedtex.crm;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class DevotedTexApplication {

    public static void main(String[] args) {
        SpringApplication.run(DevotedTexApplication.class, args);
    }
}
