package dev.carlosramosm.mybank.authorization.exception;

import dev.carlosramosm.mybank.authorization.dto.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    static final String INVALID_CREDENTIALS = "invalid credentials";

    /**
     * Unknown user and wrong password produce the same response, so the endpoint does not
     * reveal which usernames exist. The specific reason is only logged.
     */
    @ExceptionHandler(AuthFailedException.class)
    @ResponseStatus(HttpStatus.UNAUTHORIZED)
    public ErrorResponse handleAuthFailed(final AuthFailedException err) {
        log.debug("Authentication failed: {}", err.getMessage());
        return ErrorResponse.of(INVALID_CREDENTIALS);
    }
}
