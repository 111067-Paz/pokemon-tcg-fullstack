package ar.edu.utn.frc.tup.piii.exceptions;

import ar.edu.utn.frc.tup.piii.dtos.common.ErrorApi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class GlobalExceptionHandlerTest {

  private GlobalExceptionHandler handler;

  @BeforeEach
  void setUp() {
    handler = new GlobalExceptionHandler();
  }

  @Test
  void handleUserNotFound_shouldReturn404() {
    UserNotFoundException ex = new UserNotFoundException(1L);
    ResponseEntity<ErrorApi> response = handler.handleUserNotFound(ex);

    assertEquals(404, response.getStatusCode().value());
    assertTrue(response.getBody().getMessage().contains("1"));
  }

  @Test
  void handleUserNotFound_withStringIdentifier() {
    UserNotFoundException ex = new UserNotFoundException("test@test.com");
    ResponseEntity<ErrorApi> response = handler.handleUserNotFound(ex);

    assertEquals(404, response.getStatusCode().value());
    assertTrue(response.getBody().getMessage().contains("test@test.com"));
  }

  @Test
  void handleDeckNotFound_shouldReturn404() {
    DeckNotFoundException ex = new DeckNotFoundException(10L);
    ResponseEntity<ErrorApi> response = handler.handleDeckNotFound(ex);

    assertEquals(404, response.getStatusCode().value());
    assertTrue(response.getBody().getMessage().contains("10"));
  }

  @Test
  void handleDeckAccess_shouldReturn403() {
    DeckAccessDeniedException ex = new DeckAccessDeniedException(10L);
    ResponseEntity<ErrorApi> response = handler.handleDeckAccess(ex);

    assertEquals(403, response.getStatusCode().value());
  }

  @Test
  void handleCardNotFound_shouldReturn404() {
    CardNotFoundException ex = new CardNotFoundException("xy1-999");
    ResponseEntity<ErrorApi> response = handler.handleCardNotFound(ex);

    assertEquals(404, response.getStatusCode().value());
    assertTrue(response.getBody().getMessage().contains("xy1-999"));
  }

  @Test
  void handleCardNotInDeck_shouldReturn404() {
    CardNotInDeckException ex = new CardNotInDeckException("xy1-1", 10L);
    ResponseEntity<ErrorApi> response = handler.handleCardNotInDeck(ex);

    assertEquals(404, response.getStatusCode().value());
    assertTrue(response.getBody().getMessage().contains("xy1-1"));
  }

  @Test
  void handleInvalidCredentials_shouldReturn401() {
    InvalidCredentialsException ex = new InvalidCredentialsException();
    ResponseEntity<ErrorApi> response = handler.handleInvalidCredentials(ex);

    assertEquals(401, response.getStatusCode().value());
  }

  @Test
  void handleBadCredentials_shouldReturn401() {
    BadCredentialsException ex = new BadCredentialsException("bad creds");
    ResponseEntity<ErrorApi> response = handler.handleBadCredentials(ex);

    assertEquals(401, response.getStatusCode().value());
    assertEquals("Incorrect email or password.", response.getBody().getMessage());
  }

  @Test
  void handleDisabled_shouldReturn401() {
    DisabledException ex = new DisabledException("disabled");
    ResponseEntity<ErrorApi> response = handler.handleDisabled(ex);

    assertEquals(401, response.getStatusCode().value());
    assertEquals("Account is disabled.", response.getBody().getMessage());
  }

  @Test
  void handleGeneric_shouldReturn500() {
    Exception ex = new RuntimeException("generic error");
    ResponseEntity<ErrorApi> response = handler.handleGeneric(ex);

    assertEquals(500, response.getStatusCode().value());
    assertEquals("Internal server error. Please try again later.",
            response.getBody().getMessage());
  }

  @Test
  @DisplayName("handleGameNotFound returns 404 with error payload")
  void handleGameNotFound_returnsNotFound() {
    // GIVEN
    GlobalExceptionHandler handler = new GlobalExceptionHandler();
    GameNotFoundException exception = new GameNotFoundException("Game not found");

    // WHEN
    ResponseEntity<ErrorApi> response = handler.handleGameNotFound(exception);

    // THEN
    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    assertNotNull(response.getBody());
    assertEquals(HttpStatus.NOT_FOUND.value(), response.getBody().getStatus());
    assertEquals("Not Found", response.getBody().getError());
    assertEquals("Game not found", response.getBody().getMessage());
    assertNotNull(response.getBody().getTimestamp());
  }
  /*
  @Test
  @DisplayName("handleGeneral returns 500 with generic message")
  void handleGeneral_returnsInternalServerError() {
    // GIVEN
    GlobalExceptionHandler handler = new GlobalExceptionHandler();
    Exception exception = new Exception("Unexpected");

    // WHEN
    ResponseEntity<ErrorApi> response = handler.handleGeneral(exception);

    // THEN
    assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
    assertNotNull(response.getBody());
    assertEquals(HttpStatus.INTERNAL_SERVER_ERROR.value(), response.getBody().getStatus());
    assertEquals("Internal Server Error", response.getBody().getError());
    assertEquals("Internal server error", response.getBody().getMessage());
    assertNotNull(response.getBody().getTimestamp());
  }*/

  @Test
  @DisplayName("handleIllegalArgument returns 400 with provided message")
  void handleIllegalArgument_returnsBadRequest() {
    // GIVEN
    GlobalExceptionHandler handler = new GlobalExceptionHandler();
    IllegalArgumentException exception = new IllegalArgumentException("Invalid input");

    // WHEN
    ResponseEntity<ErrorApi> response = handler.handleIllegalArgument(exception);

    // THEN
    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    assertNotNull(response.getBody());
    assertEquals(HttpStatus.BAD_REQUEST.value(), response.getBody().getStatus());
    assertEquals("Bad Request", response.getBody().getError());
    assertEquals("Invalid input", response.getBody().getMessage());
    assertNotNull(response.getBody().getTimestamp());
  }

  @Test
  @DisplayName("handleDeckValidation returns 400 with error payload")
  void handleDeckValidation_returnsBadRequest() {
    // GIVEN
    GlobalExceptionHandler handler = new GlobalExceptionHandler();
    DeckValidationException exception = new DeckValidationException("Deck with id 1 is not valid for match play.");

    // WHEN
    ResponseEntity<ErrorApi> response = handler.handleDeckValidation(exception);

    // THEN
    assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    assertNotNull(response.getBody());
    assertEquals(HttpStatus.BAD_REQUEST.value(), response.getBody().getStatus());
    assertEquals("Bad Request", response.getBody().getError());
    assertEquals("Deck with id 1 is not valid for match play.", response.getBody().getMessage());
    assertNotNull(response.getBody().getTimestamp());
  }

  @Test
  void handleIllegalState_shouldReturn409() {
    IllegalStateException ex = new IllegalStateException("Match 1 is not in SETUP status. Current: WAITING");
    ResponseEntity<ErrorApi> response = handler.handleIllegalState(ex);

    assertEquals(409, response.getStatusCode().value());
    assertEquals("Match 1 is not in SETUP status. Current: WAITING", response.getBody().getMessage());
  }

  @Test
  void handleConcurrentAction_shouldReturn409() {
    ConcurrentActionException ex = new ConcurrentActionException("Match is locked by another action");
    ResponseEntity<ErrorApi> response = handler.handleConcurrentAction(ex);

    assertEquals(409, response.getStatusCode().value());
    assertEquals("Match is locked by another action", response.getBody().getMessage());
  }

  @Test
  void handleOptimisticLock_shouldReturn409() {
    jakarta.persistence.OptimisticLockException ex = new jakarta.persistence.OptimisticLockException("Lock failed");
    ResponseEntity<ErrorApi> response = handler.handleOptimisticLock(ex);

    assertEquals(409, response.getStatusCode().value());
    assertEquals("Concurrent action detected. Please retry.", response.getBody().getMessage());
  }

  @Test
  void handleExternalService_shouldReturn502() {
    ExternalServiceException ex = new ExternalServiceException("API failed");
    ResponseEntity<ErrorApi> response = handler.handleExternalService(ex);

    assertEquals(502, response.getStatusCode().value());
    assertEquals("API failed", response.getBody().getMessage());
  }

  @Test
  @DisplayName("handleMatchNotFound returns 404 with error payload")
  void handleMatchNotFound_shouldReturn404() {
    // GIVEN
    MatchNotFoundException exception = new MatchNotFoundException(999L);

    // WHEN
    ResponseEntity<ErrorApi> response = handler.handleMatchNotFound(exception);

    // THEN
    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    assertNotNull(response.getBody());
    assertEquals(HttpStatus.NOT_FOUND.value(), response.getBody().getStatus());
    assertEquals("Not Found", response.getBody().getError());
    assertTrue(response.getBody().getMessage().contains("999"));
    assertNotNull(response.getBody().getTimestamp());
  }

  @Test
  @DisplayName("handleMatchNotJoinableException returns 409 with error payload")
  void handleMatchNotJoinable_shouldReturn409() {
    // GIVEN
    MatchNotJoinableException exception = new MatchNotJoinableException(123L);

    // WHEN
    ResponseEntity<ErrorApi> response = handler.handleMatchConflict(exception);

    // THEN
    assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    assertNotNull(response.getBody());
    assertEquals(HttpStatus.CONFLICT.value(), response.getBody().getStatus());
    assertEquals("Conflict", response.getBody().getError());
    assertTrue(response.getBody().getMessage().contains("123"));
    assertNotNull(response.getBody().getTimestamp());
  }

  @Test
  @DisplayName("handleMatchAlreadyFullException returns 409 with error payload")
  void handleMatchAlreadyFull_shouldReturn409() {
    // GIVEN
    MatchAlreadyFullException exception = new MatchAlreadyFullException(456L);

    // WHEN
    ResponseEntity<ErrorApi> response = handler.handleMatchConflict(exception);

    // THEN
    assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    assertNotNull(response.getBody());
    assertEquals(HttpStatus.CONFLICT.value(), response.getBody().getStatus());
    assertEquals("Conflict", response.getBody().getError());
    assertTrue(response.getBody().getMessage().contains("456"));
    assertNotNull(response.getBody().getTimestamp());
  }

  @Test
  @DisplayName("handlePlayerAlreadyInMatchException returns 409 with error payload")
  void handlePlayerAlreadyInMatch_shouldReturn409() {
    // GIVEN
    PlayerAlreadyInMatchException exception = new PlayerAlreadyInMatchException(100L, 200L);

    // WHEN
    ResponseEntity<ErrorApi> response = handler.handleMatchConflict(exception);

    // THEN
    assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    assertNotNull(response.getBody());
    assertEquals(HttpStatus.CONFLICT.value(), response.getBody().getStatus());
    assertEquals("Conflict", response.getBody().getError());
    assertTrue(response.getBody().getMessage().contains("100"));
    assertTrue(response.getBody().getMessage().contains("200"));
    assertNotNull(response.getBody().getTimestamp());
  }
}
