package ar.edu.utn.frc.tup.piii.dtos.game.action;

import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import ar.edu.utn.frc.tup.piii.services.game.action.EvolvePokemon;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class EvolvePokemonRequestTest {

    @Test
    void testEmptyConstructor() {
        EvolvePokemonRequest request = new EvolvePokemonRequest();
        
        assertEquals(GameActionType.EVOLVE_POKEMON, request.getType());
        assertNull(request.getCardId());
        assertNull(request.getTargetPokemonId());
    }

    @Test
    void testConstructorWithParams() {
        UUID cardId = UUID.randomUUID();
        Long targetId = 42L;
        EvolvePokemonRequest request = new EvolvePokemonRequest(cardId, targetId);
        
        assertEquals(GameActionType.EVOLVE_POKEMON, request.getType());
        assertEquals(cardId, request.getCardId());
        assertEquals(targetId, request.getTargetPokemonId());
    }

    @Test
    void testToAction_WithNonNullFields() {
        UUID cardId = UUID.randomUUID();
        Long targetId = 42L;
        EvolvePokemonRequest request = new EvolvePokemonRequest(cardId, targetId);
        
        EvolvePokemon action = request.toAction();
        
        assertNotNull(action);
    }
    
    @Test
    void testToAction_WithNullFields() {
        EvolvePokemonRequest request = new EvolvePokemonRequest();
        EvolvePokemon action = request.toAction();
        
        assertNotNull(action);
    }
}
