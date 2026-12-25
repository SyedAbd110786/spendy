package com.spendy;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SpendyApplication {
    public static void main(String[] args) {
        SpringApplication.run(SpendyApplication.class, args);
    }
}
