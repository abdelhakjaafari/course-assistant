package io.github.abdelhakjaafari.course;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

@ConfigurationProperties("app")
record AppProperties(String teacherPassword, double minimumSimilarity) {

    AppProperties {
        if (!StringUtils.hasText(teacherPassword)) {
            throw new IllegalArgumentException("TEACHER_PASSWORD must be set");
        }
    }
}
