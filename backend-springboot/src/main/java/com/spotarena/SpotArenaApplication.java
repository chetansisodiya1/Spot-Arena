package com.spotarena;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SpotArenaApplication {

    public static void main(String[] args) {
        SpringApplication.run(SpotArenaApplication.class, args);
    }
}
