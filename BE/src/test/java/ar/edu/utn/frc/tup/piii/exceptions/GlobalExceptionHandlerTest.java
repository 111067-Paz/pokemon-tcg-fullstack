package ar.edu.utn.frc.tup.piii.exceptions;

import ar.edu.utn.frc.tup.piii.dtos.common.ErrorApi;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class GlobalExceptionHandlerTest {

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
  }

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
  @DisplayName("handleDeckValidation returns 404 with error payload")
  void handleDeckValidation_returnsNotFound() {
    // GIVEN
    GlobalExceptionHandler handler = new GlobalExceptionHandler();
    DeckValidationException exception = new DeckValidationException("Deck with id 1 was not found.");

    // WHEN
    ResponseEntity<ErrorApi> response = handler.handleDeckValidation(exception);

    // THEN
    assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    assertNotNull(response.getBody());
    assertEquals(HttpStatus.NOT_FOUND.value(), response.getBody().getStatus());
    assertEquals("Not Found", response.getBody().getError());
    assertEquals("Deck with id 1 was not found.", response.getBody().getMessage());
    assertNotNull(response.getBody().getTimestamp());
  }
}
