package ar.edu.utn.frc.tup.piii.dtos.game.action;

import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import ar.edu.utn.frc.tup.piii.services.game.action.PlayStadium;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PlayStadiumRequestTest {

    @Test
    void testEmptyConstructor() {
        PlayStadiumRequest request = new PlayStadiumRequest();
        
        assertEquals(GameActionType.PLAY_STADIUM, request.getType());
        assertNull(request.getCardId());
    }

    @Test
    void testConstructorWithParams() {
        UUID cardId = UUID.randomUUID();
        PlayStadiumRequest request = new PlayStadiumRequest(cardId);
        
        assertEquals(GameActionType.PLAY_STADIUM, request.getType());
        assertEquals(cardId, request.getCardId());
    }

    @Test
    void testToAction_WithNonNullFields() {
        UUID cardId = UUID.randomUUID();
        PlayStadiumRequest request = new PlayStadiumRequest(cardId);
        
        PlayStadium action = request.toAction();
        
        assertNotNull(action);
    }
    
    @Test
    void testToAction_WithNullFields() {
        PlayStadiumRequest request = new PlayStadiumRequest();
        PlayStadium action = request.toAction();
        
        assertNotNull(action);
    }
}
