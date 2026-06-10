package ar.edu.utn.frc.tup.piii.exceptions;

import ar.edu.utn.frc.tup.piii.dtos.common.ErrorApi;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * Global exception handler for REST controllers.
 * Handles application-wide exceptions and returns appropriate HTTP responses.
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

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

    @ExceptionHandler(MatchNotFoundException.class)
    public ResponseEntity<ErrorApi> handleMatchNotFound(MatchNotFoundException exception) {
        log.warn("Match not found: {}", exception.getMessage());
        ErrorApi errorResponse = ErrorApi.builder()
                .timestamp(LocalDateTime.now().format(FORMATTER))
                .status(HttpStatus.NOT_FOUND.value())
                .error(HttpStatus.NOT_FOUND.getReasonPhrase())
                .message(exception.getMessage())
                .build();
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse);
    }

    @ExceptionHandler({MatchNotJoinableException.class, MatchAlreadyFullException.class, PlayerAlreadyInMatchException.class})
    public ResponseEntity<ErrorApi> handleMatchConflict(RuntimeException exception) {
        log.warn("Match conflict: {}", exception.getMessage());
        ErrorApi errorResponse = ErrorApi.builder()
                .timestamp(LocalDateTime.now().format(FORMATTER))
                .status(HttpStatus.CONFLICT.value())
                .error(HttpStatus.CONFLICT.getReasonPhrase())
                .message(exception.getMessage())
                .build();
        return ResponseEntity.status(HttpStatus.CONFLICT).body(errorResponse);
    }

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

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleUserNotFound(UserNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(DeckNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleDeckNotFound(DeckNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(DeckAccessDeniedException.class)
    public ResponseEntity<Map<String, Object>> handleDeckAccess(DeckAccessDeniedException ex) {
        return error(HttpStatus.FORBIDDEN, ex.getMessage());
    }

    @ExceptionHandler(CardNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleCardNotFound(CardNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(CardNotInDeckException.class)
    public ResponseEntity<Map<String, Object>> handleCardNotInDeck(CardNotInDeckException ex) {
        return error(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidCredentials(InvalidCredentialsException ex) {
        return error(HttpStatus.UNAUTHORIZED, ex.getMessage());
    }

    // ── Spring Security ───────────────────────────────────────────────

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<Map<String, Object>> handleBadCredentials(BadCredentialsException ex) {
        return error(HttpStatus.UNAUTHORIZED, "Email o contraseña incorrectos.");
    }

    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<Map<String, Object>> handleDisabled(DisabledException ex) {
        return error(HttpStatus.UNAUTHORIZED, "La cuenta está desactivada.");
    }

    // ── Concurrency y Optimistic Locking ──────────────────────────────

    @ExceptionHandler(ConcurrentActionException.class)
    public ResponseEntity<Map<String, Object>> handleConcurrentAction(ConcurrentActionException ex) {
        return error(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler({
            jakarta.persistence.OptimisticLockException.class,
            org.springframework.orm.ObjectOptimisticLockingFailureException.class
    })
    public ResponseEntity<Map<String, Object>> handleOptimisticLock(Exception ex) {
        log.warn("Optimistic lock failure detected: {}", ex.getMessage());
        return error(HttpStatus.CONFLICT, "Concurrent action detected. Please retry.");
    }

    // ── ONLY GENERIC MANAGER ──────────────────────────────────────

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneric(Exception ex) {
        log.error("Unexpected error", ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR,
                "Error interno del servidor. Intentá de nuevo más tarde.");
    }

    // ── Validation Errors Handler ─────────────────────────────────────

    @ExceptionHandler(org.springframework.web.bind.MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationExceptions(
            org.springframework.web.bind.MethodArgumentNotValidException ex) {

        java.util.List<Map<String, String>> fieldErrors = ex.getBindingResult()
                .getFieldErrors().stream()
                .map(error -> Map.of(
                        "field", error.getField(),
                        "code", resolveValidationCode(error.getCode())
                )).toList();

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "timestamp", LocalDateTime.now().toString(),
                "status",    HttpStatus.BAD_REQUEST.value(),
                "error",     HttpStatus.BAD_REQUEST.getReasonPhrase(),
                "message",   "Validation failed for request payload",
                "errors",    fieldErrors
        ));
    }

    private String resolveValidationCode(String constraintCode) {
        if (constraintCode == null) return "VALIDATION_ERROR";
        return switch (constraintCode) {
            case "NotBlank"       -> "NOT_BLANK";
            case "NotNull"        -> "NOT_NULL";
            case "Email"          -> "INVALID_EMAIL";
            case "Positive"       -> "POSITIVE";
            case "PositiveOrZero" -> "POSITIVE_OR_ZERO";
            case "Size"           -> "INVALID_SIZE";
            default               -> "VALIDATION_ERROR";
        };
    }

    // ── Helper ───────────────────────────────────────────────────────

    private ResponseEntity<Map<String, Object>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of(
                "timestamp", LocalDateTime.now().toString(),
                "status",    status.value(),
                "error",     status.getReasonPhrase(),
                "message",   message
        ));
    }
}