package io.github.abdelhakjaafari.course;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts.FontName;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.context.annotation.Import;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

/** Calls the running application over HTTP, with a real PostgreSQL and prepared model replies. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import({TestcontainersConfiguration.class, FakeModels.class})
class CourseAssistantTests {

    private static final String PASSWORD = "local-teacher-password";
    private static final ParameterizedTypeReference<Map<String, Object>> OBJECT = new ParameterizedTypeReference<>() {
    };

    @Autowired
    Environment environment;
    @Autowired
    JdbcClient jdbc;
    @Autowired
    FakeModels.FakeChat model;

    RestClient http;

    @BeforeEach
    void connect() {
        http = RestClient.builder()
                .baseUrl("http://localhost:" + environment.getRequiredProperty("local.server.port"))
                .defaultStatusHandler(HttpStatusCode::isError, (request, response) -> {
                })
                .build();
        model.reply = null;
        model.lastPrompt = null;
    }

    @Test
    void answersAndCitesThePage() throws Exception {
        String course = add("Electricity voltage current resistance", "Gravity pulls falling objects downward");
        model.reply = """
                {"found": true, "answer": "Gravity.", "pages": [2]}""";

        Map<String, Object> answer = ask(course, "Why are falling objects pulled downward by gravity?").getBody();

        assertThat(answer).containsEntry("found", true).containsEntry("text", "Gravity.");
        assertThat(sources(answer)).singleElement().satisfies(source -> {
            assertThat(source).containsEntry("page", 2);
            assertThat(source.get("text").toString()).contains("Gravity pulls falling objects");
        });
        assertThat(model.lastPrompt).contains("[page 2]").contains("Gravity pulls falling objects");
    }

    @Test
    void neverShowsAPageTheModelInvented() throws Exception {
        String course = add("Gravity pulls falling objects downward");
        model.reply = """
                {"found": true, "answer": "Something wrong.", "pages": [99]}""";

        assertThat(ask(course, "gravity pulls falling objects").getBody()).containsEntry("found", false);
    }

    @Test
    void doesNotAskTheModelWhenTheCourseSaysNothing() throws Exception {
        String course = add("Gravity pulls falling objects downward");

        assertThat(ask(course, "Which football club won yesterday?").getBody()).containsEntry("found", false);
        assertThat(model.lastPrompt).isNull();
    }

    @Test
    void neverUsesAnotherCourse() throws Exception {
        add("Gravity pulls falling objects downward");
        String other = add("Electricity voltage current resistance");

        assertThat(ask(other, "gravity pulls falling objects downward").getBody()).containsEntry("found", false);
        assertThat(model.lastPrompt).isNull();
    }

    @Test
    void reportsWhenTheModelIsDown() throws Exception {
        String course = add("Gravity pulls falling objects downward");

        assertThat(ask(course, "gravity pulls falling objects").getStatusCode().value()).isEqualTo(502);
    }

    @Test
    void dropsBadlyFormedQuizQuestions() throws Exception {
        String course = add("Gravity pulls falling objects downward");
        model.reply = """
                {"questions": [
                  {"question": "Good?", "choices": ["a", "b", "c", "d"], "correctChoice": 1, "page": 1},
                  {"question": "Twice the same choice?", "choices": ["a", "a", "c", "d"], "correctChoice": 1, "page": 1},
                  {"question": "Impossible answer?", "choices": ["a", "b", "c", "d"], "correctChoice": 4, "page": 1},
                  {"question": "Unknown page?", "choices": ["a", "b", "c", "d"], "correctChoice": 0, "page": 7}
                ]}""";

        Map<String, Object> quiz = http.post().uri("/api/courses/{id}/quiz?count=4", course).retrieve().body(OBJECT);

        assertThat((List<?>) quiz.get("questions")).singleElement()
                .satisfies(question -> assertThat(((Map<?, ?>) question).get("question")).isEqualTo("Good?"));
    }

    @Test
    void onlyTheTeacherAddsAndDeletesCourses() throws Exception {
        assertThat(upload(pdf("Some text here"), null).getStatusCode().value()).isEqualTo(401);
        assertThat(upload(pdf("Some text here"), "wrong").getStatusCode().value()).isEqualTo(401);
        String course = add("Gravity pulls falling objects downward");
        assertThat(delete(course, null)).isEqualTo(401);
        assertThat(ask(course, "gravity").getStatusCode().value()).isNotEqualTo(404);

        assertThat(delete(course, PASSWORD)).isEqualTo(204);

        assertThat(ask(course, "gravity").getStatusCode().value()).isEqualTo(404);
        assertThat(jdbc.sql("select count(*) from vector_store where metadata ->> 'courseId' = ?").param(course)
                .query(Integer.class).single()).isZero();
    }

    @Test
    void refusesFilesItCannotRead() throws Exception {
        assertThat(upload("not a pdf".getBytes(), PASSWORD).getStatusCode().value()).isEqualTo(422);
        ResponseEntity<Map<String, Object>> scanned = upload(pdf(""), PASSWORD);
        assertThat(scanned.getStatusCode().value()).isEqualTo(422);
        assertThat(scanned.getBody().get("detail").toString()).contains("Scanned pages");
    }

    @Test
    void refusesEmptyQuestionsAndUnknownCourses() throws Exception {
        String course = add("Gravity pulls falling objects downward");
        assertThat(ask(course, " ").getStatusCode().value()).isEqualTo(400);
        assertThat(ask(UUID.randomUUID().toString(), "gravity").getStatusCode().value()).isEqualTo(404);
    }

    private String add(String... pages) throws IOException {
        ResponseEntity<Map<String, Object>> response = upload(pdf(pages), PASSWORD);
        assertThat(response.getStatusCode().value()).isEqualTo(201);
        assertThat(response.getBody()).containsEntry("pages", pages.length);
        return response.getBody().get("id").toString();
    }

    private ResponseEntity<Map<String, Object>> upload(byte[] file, String password) {
        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("title", "Physics");
        form.add("file", new ByteArrayResource(file) {
            @Override
            public String getFilename() {
                return "course.pdf";
            }
        });
        return http.post().uri("/api/courses").headers(headers -> {
            if (password != null) {
                headers.setBasicAuth("teacher", password);
            }
        }).body(form).retrieve().toEntity(OBJECT);
    }

    private int delete(String course, String password) {
        return http.delete().uri("/api/courses/{id}", course).headers(headers -> {
            if (password != null) {
                headers.setBasicAuth("teacher", password);
            }
        }).retrieve().toBodilessEntity().getStatusCode().value();
    }

    private ResponseEntity<Map<String, Object>> ask(String course, String question) {
        return http.post().uri("/api/courses/{id}/questions", course).body(Map.of("question", question)).retrieve()
                .toEntity(OBJECT);
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> sources(Map<String, Object> answer) {
        return (List<Map<String, Object>>) answer.get("sources");
    }

    private static byte[] pdf(String... pages) throws IOException {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            for (String text : pages) {
                PDPage page = new PDPage();
                document.addPage(page);
                try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                    content.beginText();
                    content.setFont(new PDType1Font(FontName.HELVETICA), 12);
                    content.newLineAtOffset(50, 700);
                    content.showText(text);
                    content.endText();
                }
            }
            document.save(out);
            return out.toByteArray();
        }
    }
}
