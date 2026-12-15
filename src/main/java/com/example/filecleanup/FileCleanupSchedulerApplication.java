package com.example.filecleanup;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class FileCleanupSchedulerApplication {

    public static void main(String[] args) {
        SpringApplication.run(FileCleanupSchedulerApplication.class, args);
    }
}
