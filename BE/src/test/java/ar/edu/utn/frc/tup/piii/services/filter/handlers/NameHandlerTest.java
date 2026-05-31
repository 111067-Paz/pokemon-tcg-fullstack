package ar.edu.utn.frc.tup.piii.services.filter.handlers;

import ar.edu.utn.frc.tup.piii.dtos.card.CardSearchRequest;
import ar.edu.utn.frc.tup.piii.entities.Card;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NameHandlerTest {

  @Mock
  private CardRepository cardRepository;

  @Test
  @DisplayName("canHandle: returns true when name is not blank")
  void canHandle_returnsTrue_whenNameNotBlank() {
    // GIVEN
    NameHandler handler = new NameHandler(cardRepository);
    CardSearchRequest request = CardSearchRequest.builder().name("Pikachu").build();

    // WHEN
    boolean result = handler.canHandle(request);

    // THEN
    assertTrue(result);
  }

  @Test
  @DisplayName("canHandle: returns false when name is null")
  void canHandle_returnsFalse_whenNameNull() {
    // GIVEN
    NameHandler handler = new NameHandler(cardRepository);
    CardSearchRequest request = CardSearchRequest.builder().name(null).build();

    // WHEN
    boolean result = handler.canHandle(request);

    // THEN
    assertFalse(result);
  }

  @Test
  @DisplayName("canHandle: returns false when name is blank")
  void canHandle_returnsFalse_whenNameBlank() {
    // GIVEN
    NameHandler handler = new NameHandler(cardRepository);
    CardSearchRequest request = CardSearchRequest.builder().name("   ").build();

    // WHEN
    boolean result = handler.canHandle(request);

    // THEN
    assertFalse(result);
  }

  @Test
  @DisplayName("execute: delegates to repository findByNameContainingIgnoreCase")
  void execute_delegatesToRepository() {
    // GIVEN
    NameHandler handler = new NameHandler(cardRepository);
    CardSearchRequest request = CardSearchRequest.builder().name("Pikachu").build();
    List<Card> expected = Collections.emptyList();
    when(cardRepository.findByNameContainingIgnoreCase("Pikachu")).thenReturn(expected);

    // WHEN
    List<Card> result = handler.execute(request);

    // THEN
    assertEquals(expected, result);
    verify(cardRepository).findByNameContainingIgnoreCase("Pikachu");
  }
}
