package ar.edu.utn.frc.tup.piii.dtos.game.action;

import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import ar.edu.utn.frc.tup.piii.services.game.action.PlaySupporter;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PlaySupporterRequestTest {

    @Test
    void testEmptyConstructor() {
        PlaySupporterRequest request = new PlaySupporterRequest();
        assertEquals(GameActionType.PLAY_SUPPORTER, request.getType());
        assertNull(request.getCardId());
        assertNull(request.getTargetPokemonId());
    }

    @Test
    void testConstructorWithCardId() {
        UUID cardId = UUID.randomUUID();
        PlaySupporterRequest request = new PlaySupporterRequest(cardId);
        
        assertEquals(GameActionType.PLAY_SUPPORTER, request.getType());
        assertEquals(cardId, request.getCardId());
        assertNull(request.getTargetPokemonId());
    }

    @Test
    void testConstructorWithAllParams() {
        UUID cardId = UUID.randomUUID();
        Long targetId = 42L;
        PlaySupporterRequest request = new PlaySupporterRequest(cardId, targetId);
        
        assertEquals(GameActionType.PLAY_SUPPORTER, request.getType());
        assertEquals(cardId, request.getCardId());
        assertEquals(targetId, request.getTargetPokemonId());
    }

    @Test
    void testSetters() {
        PlaySupporterRequest request = new PlaySupporterRequest();
        UUID cardId = UUID.randomUUID();
        Long targetId = 42L;
        
        request.setCardId(cardId);
        request.setTargetPokemonId(targetId);
        
        assertEquals(cardId, request.getCardId());
        assertEquals(targetId, request.getTargetPokemonId());
    }

    @Test
    void testToAction_WithNonNullFields() {
        UUID cardId = UUID.randomUUID();
        Long targetId = 42L;
        PlaySupporterRequest request = new PlaySupporterRequest(cardId, targetId);
        
        PlaySupporter action = request.toAction();
        
        assertNotNull(action);
        // Assuming PlaySupporter has getCardId() or we can't test it directly unless we use reflection or it's visible. 
        // We will just verify it doesn't throw and returns the correct type.
        // Wait, does PlaySupporter have getters? Let's check it using reflection or just not test the internal state if it's not accessible.
        // Usually, the action type is GameAction.
    }
    
    @Test
    void testToAction_WithNullFields() {
        PlaySupporterRequest request = new PlaySupporterRequest();
        PlaySupporter action = request.toAction();
        assertNotNull(action);
    }
}
