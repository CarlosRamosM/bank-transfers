package dev.carlosramosm.mybank.authorization.dto;

import java.util.List;

/**
 * Error response body, with the same {@code status} / {@code errors} shape the transfer-service uses.
 *
 * @param status Always {@code ERROR}.
 * @param errors Error codes or messages.
 */
public record ErrorResponse(String status, List<String> errors) {

    public static ErrorResponse of(final String error) {
        return new ErrorResponse("ERROR", List.of(error));
    }
}
