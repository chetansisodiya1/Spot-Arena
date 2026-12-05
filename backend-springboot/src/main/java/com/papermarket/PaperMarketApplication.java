package com.papermarket;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class PaperMarketApplication {

    public static void main(String[] args) {
        SpringApplication.run(PaperMarketApplication.class, args);
    }
}
