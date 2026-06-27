package ar.edu.utn.frc.tup.piii.dtos.game.action;

import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import ar.edu.utn.frc.tup.piii.services.game.action.UseAbility;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UseAbilityRequestTest {

    @Test
    void defaultConstructor_setsActionType() {
        UseAbilityRequest req = new UseAbilityRequest();

        assertEquals(GameActionType.USE_ABILITY, req.getType());
        assertNull(req.getPokemonId());
        assertEquals(0, req.getAbilityIndex());
        assertNull(req.getSourcePokemonId());
        assertNull(req.getTargetPokemonId());
    }

    @Test
    void twoArgConstructor_setsFields() {
        UseAbilityRequest req = new UseAbilityRequest(5L, 2);

        assertEquals(GameActionType.USE_ABILITY, req.getType());
        assertEquals(5L, req.getPokemonId());
        assertEquals(2, req.getAbilityIndex());
        assertNull(req.getSourcePokemonId());
        assertNull(req.getTargetPokemonId());
    }

    @Test
    void fourArgConstructor_setsAllFields() {
        UseAbilityRequest req = new UseAbilityRequest(10L, 1, 20L, 30L);

        assertEquals(GameActionType.USE_ABILITY, req.getType());
        assertEquals(10L, req.getPokemonId());
        assertEquals(1, req.getAbilityIndex());
        assertEquals(20L, req.getSourcePokemonId());
        assertEquals(30L, req.getTargetPokemonId());
    }

    @Test
    void toAction_mapsAllFields() {
        UseAbilityRequest req = new UseAbilityRequest(10L, 1, 20L, 30L);

        UseAbility action = req.toAction();

        assertEquals(10L, action.pokemonId());
        assertEquals(1, action.abilityIndex());
        assertEquals(20L, action.sourcePokemonId());
        assertEquals(30L, action.targetPokemonId());
    }

    @Test
    void toAction_withNullOptionalFields_returnsNulls() {
        UseAbilityRequest req = new UseAbilityRequest(5L, 0);

        UseAbility action = req.toAction();

        assertEquals(5L, action.pokemonId());
        assertEquals(0, action.abilityIndex());
        assertNull(action.sourcePokemonId());
        assertNull(action.targetPokemonId());
    }
}
