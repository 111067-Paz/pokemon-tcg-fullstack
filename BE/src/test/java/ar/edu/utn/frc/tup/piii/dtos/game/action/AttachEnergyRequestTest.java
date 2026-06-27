package ar.edu.utn.frc.tup.piii.dtos.game.action;

import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import ar.edu.utn.frc.tup.piii.services.game.action.AttachEnergy;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class AttachEnergyRequestTest {

    @Test
    void testEmptyConstructor() {
        AttachEnergyRequest request = new AttachEnergyRequest();
        
        assertEquals(GameActionType.ATTACH_ENERGY, request.getType());
        assertNull(request.getEnergyCardId());
        assertNull(request.getTargetPokemonId());
    }

    @Test
    void testConstructorWithParams() {
        UUID cardId = UUID.randomUUID();
        Long targetId = 42L;
        AttachEnergyRequest request = new AttachEnergyRequest(cardId, targetId);
        
        assertEquals(GameActionType.ATTACH_ENERGY, request.getType());
        assertEquals(cardId, request.getEnergyCardId());
        assertEquals(targetId, request.getTargetPokemonId());
    }

    @Test
    void testToAction_WithNonNullFields() {
        UUID cardId = UUID.randomUUID();
        Long targetId = 42L;
        AttachEnergyRequest request = new AttachEnergyRequest(cardId, targetId);
        
        AttachEnergy action = request.toAction();
        
        assertNotNull(action);
    }
    
    @Test
    void testToAction_WithNullFields() {
        AttachEnergyRequest request = new AttachEnergyRequest();
        AttachEnergy action = request.toAction();
        
        assertNotNull(action);
    }
}
