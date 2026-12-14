package com.hydrotreat.ai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class HydrotreatApplication {

    public static void main(String[] args) {
        SpringApplication.run(HydrotreatApplication.class, args);
    }
}
