package ar.edu.utn.frc.tup.piii.dtos.game.action;

import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import ar.edu.utn.frc.tup.piii.services.game.action.PlayBasicPokemon;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PlayBasicPokemonRequestTest {

    @Test
    void testEmptyConstructor() {
        PlayBasicPokemonRequest request = new PlayBasicPokemonRequest();
        
        assertEquals(GameActionType.PLAY_BASIC_POKEMON, request.getType());
        assertNull(request.getCardId());
    }

    @Test
    void testConstructorWithParams() {
        UUID cardId = UUID.randomUUID();
        PlayBasicPokemonRequest request = new PlayBasicPokemonRequest(cardId);
        
        assertEquals(GameActionType.PLAY_BASIC_POKEMON, request.getType());
        assertEquals(cardId, request.getCardId());
    }

    @Test
    void testToAction_WithNonNullFields() {
        UUID cardId = UUID.randomUUID();
        PlayBasicPokemonRequest request = new PlayBasicPokemonRequest(cardId);
        
        PlayBasicPokemon action = request.toAction();
        
        assertNotNull(action);
    }
    
    @Test
    void testToAction_WithNullFields() {
        PlayBasicPokemonRequest request = new PlayBasicPokemonRequest();
        PlayBasicPokemon action = request.toAction();
        
        assertNotNull(action);
    }
}
