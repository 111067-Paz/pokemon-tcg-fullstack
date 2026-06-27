package ar.edu.utn.frc.tup.piii.dtos.game.action;

import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import ar.edu.utn.frc.tup.piii.services.game.action.Retreat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RetreatPokemonRequestTest {

    @Test
    void testEmptyConstructor() {
        RetreatPokemonRequest request = new RetreatPokemonRequest();
        
        assertEquals(GameActionType.RETREAT, request.getType());
        assertNull(request.getReplacementPokemonId());
    }

    @Test
    void testConstructorWithParams() {
        Long replacementId = 42L;
        RetreatPokemonRequest request = new RetreatPokemonRequest(replacementId);
        
        assertEquals(GameActionType.RETREAT, request.getType());
        assertEquals(replacementId, request.getReplacementPokemonId());
    }

    @Test
    void testToAction_WithNonNullFields() {
        Long replacementId = 42L;
        RetreatPokemonRequest request = new RetreatPokemonRequest(replacementId);
        
        Retreat action = request.toAction();
        
        assertNotNull(action);
    }
    
    @Test
    void testToAction_WithNullFields() {
        RetreatPokemonRequest request = new RetreatPokemonRequest();
        Retreat action = request.toAction();
        
        assertNotNull(action);
    }
}
