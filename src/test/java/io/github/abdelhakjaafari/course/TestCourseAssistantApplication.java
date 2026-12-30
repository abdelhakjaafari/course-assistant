package io.github.abdelhakjaafari.course;

import org.springframework.boot.SpringApplication;

/** Starts the application with its own PostgreSQL. Ollama must be running: mvn spring-boot:test-run */
public class TestCourseAssistantApplication {

    public static void main(String[] args) {
        SpringApplication.from(CourseAssistantApplication::main).with(TestcontainersConfiguration.class).run(args);
    }
}
