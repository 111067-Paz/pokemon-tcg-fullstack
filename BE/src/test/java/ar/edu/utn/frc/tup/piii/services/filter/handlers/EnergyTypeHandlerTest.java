package ar.edu.utn.frc.tup.piii.services.filter.handlers;

import ar.edu.utn.frc.tup.piii.dtos.card.CardSearchRequest;
import ar.edu.utn.frc.tup.piii.entities.Card;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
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
class EnergyTypeHandlerTest {

    @Mock
    private CardRepository cardRepository;

    @Test
    @DisplayName("canHandle: returns true when energyType is not null")
    void canHandle_returnsTrue_whenEnergyTypeNotNull() {
        // GIVEN
        EnergyTypeHandler handler = new EnergyTypeHandler(cardRepository);
        CardSearchRequest request = CardSearchRequest.builder().energyType(EnergyType.FIRE).build();

        // WHEN
        boolean result = handler.canHandle(request);

        // THEN
        assertTrue(result);
    }

    @Test
    @DisplayName("canHandle: returns false when request is null")
    void canHandle_returnsFalse_whenRequestIsNull() {
        // GIVEN
        EnergyTypeHandler handler = new EnergyTypeHandler(cardRepository);

        // WHEN
        boolean result = handler.canHandle(null);

        // THEN
        assertFalse(result);
    }

    @Test
    @DisplayName("canHandle: returns false when energyType is null")
    void canHandle_returnsFalse_whenEnergyTypeNull() {
        // GIVEN
        EnergyTypeHandler handler = new EnergyTypeHandler(cardRepository);
        CardSearchRequest request = CardSearchRequest.builder().energyType(null).build();

        // WHEN
        boolean result = handler.canHandle(request);

        // THEN
        assertFalse(result);
    }

    @Test
    @DisplayName("execute: delegates to repository findByEnergyType")
    void execute_delegatesToRepository() {
        // GIVEN
        EnergyTypeHandler handler = new EnergyTypeHandler(cardRepository);
        CardSearchRequest request = CardSearchRequest.builder().energyType(EnergyType.FIRE).build();
        List<Card> expected = Collections.emptyList();
        when(cardRepository.findByEnergyType(EnergyType.FIRE)).thenReturn(expected);

        // WHEN
        List<Card> result = handler.execute(request);

        // THEN
        assertEquals(expected, result);
        verify(cardRepository).findByEnergyType(EnergyType.FIRE);
    }
}
