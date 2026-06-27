package ar.edu.utn.frc.tup.piii.dtos.game.action;

import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import ar.edu.utn.frc.tup.piii.services.game.action.DeclareAttack;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DeclareAttackRequestTest {

    @Test
    void testEmptyConstructor() {
        DeclareAttackRequest request = new DeclareAttackRequest();
        
        assertEquals(GameActionType.DECLARE_ATTACK, request.getType());
        assertEquals(0, request.getAttackIndex());
        assertNull(request.getTargetPokemonId());
        assertNull(request.getChosenAttackIndex());
        assertNull(request.getChooseOption());
        assertNull(request.getTargetPokemonIds());
    }

    @Test
    void testConstructorWithAttackIndex() {
        DeclareAttackRequest request = new DeclareAttackRequest(1);
        
        assertEquals(GameActionType.DECLARE_ATTACK, request.getType());
        assertEquals(1, request.getAttackIndex());
        assertNull(request.getTargetPokemonId());
    }
    
    @Test
    void testConstructorWithAttackIndexAndTarget() {
        DeclareAttackRequest request = new DeclareAttackRequest(1, 42L);
        
        assertEquals(GameActionType.DECLARE_ATTACK, request.getType());
        assertEquals(1, request.getAttackIndex());
        assertEquals(42L, request.getTargetPokemonId());
        assertNull(request.getChosenAttackIndex());
    }

    @Test
    void testConstructorWithChosenAttackIndex() {
        DeclareAttackRequest request = new DeclareAttackRequest(1, 42L, 2);
        
        assertEquals(GameActionType.DECLARE_ATTACK, request.getType());
        assertEquals(1, request.getAttackIndex());
        assertEquals(42L, request.getTargetPokemonId());
        assertEquals(2, request.getChosenAttackIndex());
        assertNull(request.getChooseOption());
    }
    
    @Test
    void testConstructorWithChooseOption() {
        DeclareAttackRequest request = new DeclareAttackRequest(1, 42L, 2, true);
        
        assertEquals(GameActionType.DECLARE_ATTACK, request.getType());
        assertEquals(1, request.getAttackIndex());
        assertEquals(42L, request.getTargetPokemonId());
        assertEquals(2, request.getChosenAttackIndex());
        assertTrue(request.getChooseOption());
        assertNull(request.getTargetPokemonIds());
    }
    
    @Test
    void testConstructorWithTargetPokemonIds() {
        List<Long> targets = List.of(10L, 20L);
        DeclareAttackRequest request = new DeclareAttackRequest(1, 42L, 2, true, targets);
        
        assertEquals(GameActionType.DECLARE_ATTACK, request.getType());
        assertEquals(1, request.getAttackIndex());
        assertEquals(42L, request.getTargetPokemonId());
        assertEquals(2, request.getChosenAttackIndex());
        assertTrue(request.getChooseOption());
        assertEquals(targets, request.getTargetPokemonIds());
    }

    @Test
    void testToAction_WithNonNullFields() {
        List<Long> targets = List.of(10L, 20L);
        DeclareAttackRequest request = new DeclareAttackRequest(1, 42L, 2, true, targets);
        
        DeclareAttack action = request.toAction();
        assertNotNull(action);
    }
    
    @Test
    void testToAction_WithNullFields() {
        DeclareAttackRequest request = new DeclareAttackRequest();
        
        DeclareAttack action = request.toAction();
        assertNotNull(action);
    }
}
