package com.campus.study;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CampusStudyApplication {

    public static void main(String[] args) {
        // 允许启动后调用系统默认浏览器打开前端界面（Spring Boot 默认会开启 headless）
        System.setProperty("java.awt.headless", "false");
        SpringApplication.run(CampusStudyApplication.class, args);
    }
}
