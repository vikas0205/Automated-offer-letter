package com.nexacraft.hr;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class NexacraftHrApplication {
    public static void main(String[] args) {
        SpringApplication.run(NexacraftHrApplication.class, args);
    }
}
