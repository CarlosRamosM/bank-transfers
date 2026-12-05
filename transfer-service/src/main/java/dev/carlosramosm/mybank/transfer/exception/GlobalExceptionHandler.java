package dev.carlosramosm.mybank.transfer.exception;

import dev.carlosramosm.mybank.transfer.dto.TransferResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.util.List;

import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(value = TransferException.class)
    public ResponseEntity<TransferResponse> handleTransferException(Exception err) {
        var message = err.getCause() != null ? err.getCause().getMessage() : err.getMessage();
        return errorResponse(List.of(message), BAD_REQUEST);
    }

    @ExceptionHandler(value = MethodArgumentNotValidException.class)
    public ResponseEntity<TransferResponse> handleValidationException(MethodArgumentNotValidException err) {
        var messages = err.getBindingResult().getAllErrors().stream()
            .map(ObjectError::getDefaultMessage)
            .sorted()
            .toList();
        return errorResponse(messages, BAD_REQUEST);
    }

    @ExceptionHandler(value = HttpMessageNotReadableException.class)
    public ResponseEntity<TransferResponse> handleNotReadableException(HttpMessageNotReadableException err) {
        log.debug("Request body could not be read.", err);
        return errorResponse(List.of("malformed request body"), BAD_REQUEST);
    }

    @ExceptionHandler(value = RestClientException.class)
    public ResponseEntity<TransferResponse> handleRestClientException(RestClientException err) {
        log.error("Exchange rate service call failed.", err);
        return errorResponse(List.of("exchange rate service unavailable"), BAD_GATEWAY);
    }

    private ResponseEntity<TransferResponse> errorResponse(final List<String> messages, final HttpStatus status) {
        var error = new TransferResponse();
        error.setStatus("ERROR");
        error.setErrors(messages);
        error.setTaxCollected(new BigDecimal("0.00"));
        return new ResponseEntity<>(error, status);
    }
}
