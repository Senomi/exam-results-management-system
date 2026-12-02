package edu.university.sis.exam;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ExamResultsApplication {
    public static void main(String[] args) {
        SpringApplication.run(ExamResultsApplication.class, args);
    }
}
