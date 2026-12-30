package io.github.abdelhakjaafari.course;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class CourseAssistantApplication {

    public static void main(String[] args) {
        SpringApplication.run(CourseAssistantApplication.class, args);
    }
}
