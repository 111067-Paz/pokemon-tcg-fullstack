package ar.edu.utn.frc.tup.piii.dtos.game.action;

import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import ar.edu.utn.frc.tup.piii.services.game.action.AttachTool;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class AttachToolRequestTest {

    @Test
    void testEmptyConstructor() {
        AttachToolRequest request = new AttachToolRequest();
        
        assertEquals(GameActionType.ATTACH_TOOL, request.getType());
        assertNull(request.getCardId());
        assertNull(request.getTargetPokemonId());
    }

    @Test
    void testConstructorWithParams() {
        UUID cardId = UUID.randomUUID();
        Long targetId = 42L;
        AttachToolRequest request = new AttachToolRequest(cardId, targetId);
        
        assertEquals(GameActionType.ATTACH_TOOL, request.getType());
        assertEquals(cardId, request.getCardId());
        assertEquals(targetId, request.getTargetPokemonId());
    }

    @Test
    void testToAction_WithNonNullFields() {
        UUID cardId = UUID.randomUUID();
        Long targetId = 42L;
        AttachToolRequest request = new AttachToolRequest(cardId, targetId);
        
        AttachTool action = request.toAction();
        
        assertNotNull(action);
    }
    
    @Test
    void testToAction_WithNullFields() {
        AttachToolRequest request = new AttachToolRequest();
        AttachTool action = request.toAction();
        
        assertNotNull(action);
    }
}
