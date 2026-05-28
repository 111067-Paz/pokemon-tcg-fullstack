package ar.edu.utn.frc.tup.piii.services.filter.handlers;

import ar.edu.utn.frc.tup.piii.dtos.card.CardSearchRequest;
import ar.edu.utn.frc.tup.piii.entities.Card;
import ar.edu.utn.frc.tup.piii.enums.PokemonStage;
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
class StageHandlerTest {

    @Mock
    private CardRepository cardRepository;

    @Test
    @DisplayName("canHandle: returns true when stage is not null")
    void canHandle_returnsTrue_whenStageNotNull() {
        // GIVEN
        StageHandler handler = new StageHandler(cardRepository);
        CardSearchRequest request = CardSearchRequest.builder().stage(PokemonStage.STAGE_1).build();

        // WHEN
        boolean result = handler.canHandle(request);

        // THEN
        assertTrue(result);
    }

    @Test
    @DisplayName("canHandle: returns false when request is null")
    void canHandle_returnsFalse_whenRequestIsNull() {
        // GIVEN
        StageHandler handler = new StageHandler(cardRepository);

        // WHEN
        boolean result = handler.canHandle(null);

        // THEN
        assertFalse(result);
    }

    @Test
    @DisplayName("canHandle: returns false when stage is null")
    void canHandle_returnsFalse_whenStageNull() {
        // GIVEN
        StageHandler handler = new StageHandler(cardRepository);
        CardSearchRequest request = CardSearchRequest.builder().stage(null).build();

        // WHEN
        boolean result = handler.canHandle(request);

        // THEN
        assertFalse(result);
    }

    @Test
    @DisplayName("execute: delegates to repository findByStage")
    void execute_delegatesToRepository() {
        // GIVEN
        StageHandler handler = new StageHandler(cardRepository);
        CardSearchRequest request = CardSearchRequest.builder().stage(PokemonStage.STAGE_1).build();
        List<Card> expected = Collections.emptyList();
        when(cardRepository.findByStage(PokemonStage.STAGE_1)).thenReturn(expected);

        // WHEN
        List<Card> result = handler.execute(request);

        // THEN
        assertEquals(expected, result);
        verify(cardRepository).findByStage(PokemonStage.STAGE_1);
    }
}
