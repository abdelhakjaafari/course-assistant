package io.github.abdelhakjaafari.course;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/courses")
class CourseController {

    record AskRequest(@NotBlank @Size(max = 500) String question) {
    }

    private final CourseService courses;
    private final AnswerService answers;
    private final QuizService quizzes;

    CourseController(CourseService courses, AnswerService answers, QuizService quizzes) {
        this.courses = courses;
        this.answers = answers;
        this.quizzes = quizzes;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Course add(@RequestParam @NotBlank @Size(max = 200) String title, @RequestParam MultipartFile file)
            throws IOException {
        return courses.add(title, file.getBytes());
    }

    @GetMapping
    List<Course> findAll() {
        return courses.findAll();
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID id) {
        courses.delete(id);
    }

    @PostMapping("/{id}/questions")
    AnswerService.Answer ask(@PathVariable UUID id, @Valid @RequestBody AskRequest request) {
        return answers.answer(id, request.question());
    }

    @PostMapping("/{id}/quiz")
    QuizService.Quiz quiz(@PathVariable UUID id, @RequestParam(defaultValue = "5") @Min(1) @Max(10) int count) {
        return quizzes.create(id, count);
    }
}
