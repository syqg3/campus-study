package com.campus.study;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CampusStudyApplication {

    public static void main(String[] args) {
        SpringApplication.run(CampusStudyApplication.class, args);
    }
}
