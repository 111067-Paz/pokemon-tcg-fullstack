package ar.edu.utn.frc.tup.piii.services.filter.handlers;

import ar.edu.utn.frc.tup.piii.dtos.card.CardSearchRequest;
import ar.edu.utn.frc.tup.piii.entities.Card;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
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
class SupertypeHandlerTest {

  @Mock
  private CardRepository cardRepository;

  @Test
  @DisplayName("canHandle: returns true when supertype is not null")
  void canHandle_returnsTrue_whenSupertypeNotNull() {
    // GIVEN
    SupertypeHandler handler = new SupertypeHandler(cardRepository);
    CardSearchRequest request = CardSearchRequest.builder().supertype(CardSupertype.POKEMON).build();

    // WHEN
    boolean result = handler.canHandle(request);

    // THEN
    assertTrue(result);
  }

  @Test
  @DisplayName("canHandle: returns false when supertype is null")
  void canHandle_returnsFalse_whenSupertypeNull() {
    // GIVEN
    SupertypeHandler handler = new SupertypeHandler(cardRepository);
    CardSearchRequest request = CardSearchRequest.builder().supertype(null).build();

    // WHEN
    boolean result = handler.canHandle(request);

    // THEN
    assertFalse(result);
  }

  @Test
  @DisplayName("execute: delegates to repository findBySupertype")
  void execute_delegatesToRepository() {
    // GIVEN
    SupertypeHandler handler = new SupertypeHandler(cardRepository);
    CardSearchRequest request = CardSearchRequest.builder().supertype(CardSupertype.POKEMON).build();
    List<Card> expected = Collections.emptyList();
    when(cardRepository.findBySupertype(CardSupertype.POKEMON)).thenReturn(expected);

    // WHEN
    List<Card> result = handler.execute(request);

    // THEN
    assertEquals(expected, result);
    verify(cardRepository).findBySupertype(CardSupertype.POKEMON);
  }
}
