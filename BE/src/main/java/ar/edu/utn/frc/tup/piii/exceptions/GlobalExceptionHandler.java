package ar.edu.utn.frc.tup.piii.exceptions;

import ar.edu.utn.frc.tup.piii.dtos.common.ErrorApi;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Global exception handler for REST controllers.
 * Handles application-wide exceptions and returns appropriate HTTP responses.
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /**
     * Date time formatter for error timestamps.
     */
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ISO_DATE_TIME;

    /**
     * Handle GameNotFoundException.
     *
     * @param exception the GameNotFoundException
     * @return ResponseEntity with 404 status and error details
     */
    @ExceptionHandler(GameNotFoundException.class)
    public ResponseEntity<ErrorApi> handleGameNotFound(GameNotFoundException exception) {
        log.warn("Game not found: {}", exception.getMessage());

        ErrorApi errorResponse = ErrorApi.builder()
            .timestamp(LocalDateTime.now().format(FORMATTER))
            .status(HttpStatus.NOT_FOUND.value())
            .error(HttpStatus.NOT_FOUND.getReasonPhrase())
            .message(exception.getMessage())
            .build();

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse);
    }

    /**
     * Handle DeckValidationException.
     *
     * @param exception the DeckValidationException
     * @return ResponseEntity with 404 status and error details
     */
    @ExceptionHandler(DeckValidationException.class)
    public ResponseEntity<ErrorApi> handleDeckValidation(DeckValidationException exception) {
        log.warn("Deck validation error: {}", exception.getMessage());

        ErrorApi errorResponse = ErrorApi.builder()
            .timestamp(LocalDateTime.now().format(FORMATTER))
            .status(HttpStatus.NOT_FOUND.value())
            .error(HttpStatus.NOT_FOUND.getReasonPhrase())
            .message(exception.getMessage())
            .build();

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse);
    }

    /**
     * Handle generic Exception.
     *
     * @param exception the Exception
     * @return ResponseEntity with 500 status and error details
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorApi> handleGeneral(Exception exception) {
        log.error("Unexpected error", exception);

        ErrorApi errorResponse = ErrorApi.builder()
            .timestamp(LocalDateTime.now().format(FORMATTER))
            .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
            .error(HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase())
            .message("Internal server error")
            .build();

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
    }

    /**
     * Handle IllegalArgumentException.
     *
     * @param exception the IllegalArgumentException
     * @return ResponseEntity with 400 status and error details
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorApi> handleIllegalArgument(IllegalArgumentException exception) {
        log.warn("Illegal argument: {}", exception.getMessage());

        ErrorApi errorResponse = ErrorApi.builder()
            .timestamp(LocalDateTime.now().format(FORMATTER))
            .status(HttpStatus.BAD_REQUEST.value())
            .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
            .message(exception.getMessage())
            .build();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
    }
}
