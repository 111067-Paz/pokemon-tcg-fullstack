package ar.edu.utn.frc.tup.piii.exceptions;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class GameNotFoundExceptionTest {

  @Test
  @DisplayName("GameNotFoundException: message constructor sets message")
  void gameNotFoundException_messageConstructor() {
    // GIVEN
    String message = "Game not found";

    // WHEN
    GameNotFoundException exception = new GameNotFoundException(message);

    // THEN
    assertEquals(message, exception.getMessage());
    assertNull(exception.getCause());
  }

  @Test
  @DisplayName("GameNotFoundException: message and cause constructor sets fields")
  void gameNotFoundException_messageCauseConstructor() {
    // GIVEN
    String message = "Game not found";
    RuntimeException cause = new RuntimeException("Root cause");

    // WHEN
    GameNotFoundException exception = new GameNotFoundException(message, cause);

    // THEN
    assertEquals(message, exception.getMessage());
    assertEquals(cause, exception.getCause());
  }
}
