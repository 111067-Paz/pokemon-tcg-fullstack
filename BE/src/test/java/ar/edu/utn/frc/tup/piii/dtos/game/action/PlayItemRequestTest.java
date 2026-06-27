package ar.edu.utn.frc.tup.piii.dtos.game.action;

import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import ar.edu.utn.frc.tup.piii.services.game.action.PlayItem;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PlayItemRequestTest {

    @Test
    void testEmptyConstructor() {
        PlayItemRequest request = new PlayItemRequest();
        
        assertEquals(GameActionType.PLAY_ITEM, request.getType());
        assertNull(request.getCardId());
        assertNull(request.getTargetPokemonId());
    }

    @Test
    void testConstructorWithParams() {
        UUID cardId = UUID.randomUUID();
        Long targetId = 42L;
        PlayItemRequest request = new PlayItemRequest(cardId, targetId);
        
        assertEquals(GameActionType.PLAY_ITEM, request.getType());
        assertEquals(cardId, request.getCardId());
        assertEquals(targetId, request.getTargetPokemonId());
    }

    @Test
    void testToAction_WithNonNullFields() {
        UUID cardId = UUID.randomUUID();
        Long targetId = 42L;
        PlayItemRequest request = new PlayItemRequest(cardId, targetId);
        
        PlayItem action = request.toAction();
        
        assertNotNull(action);
    }
    
    @Test
    void testToAction_WithNullFields() {
        PlayItemRequest request = new PlayItemRequest();
        PlayItem action = request.toAction();
        
        assertNotNull(action);
    }
}
