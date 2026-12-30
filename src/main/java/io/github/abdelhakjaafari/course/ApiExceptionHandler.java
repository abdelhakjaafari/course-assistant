package io.github.abdelhakjaafari.course;

import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Sends every error as JSON with a readable "detail". */
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {
}
