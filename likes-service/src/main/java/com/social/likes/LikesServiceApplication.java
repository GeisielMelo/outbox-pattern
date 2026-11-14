package com.social.likes;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class LikesServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(LikesServiceApplication.class, args);
    }
}
