package io.github.abdelhakjaafari.course;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class ApiException extends ResponseStatusException {

    ApiException(HttpStatus status, String message) {
        super(status, message);
    }

    ApiException(HttpStatus status, String message, Throwable cause) {
        super(status, message, cause);
    }
}
