package com.copmap;

import jakarta.annotation.PostConstruct;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
@SpringBootApplication
@EnableScheduling // Required for Alert Service background checking
public class CopMapApplication {

    public static void main(String[] args) {
        System.out.println("Starting CopMap Backend...");
        SpringApplication.run(CopMapApplication.class, args);
    }
}
