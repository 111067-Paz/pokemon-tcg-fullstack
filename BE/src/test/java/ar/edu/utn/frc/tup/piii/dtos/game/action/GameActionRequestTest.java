package ar.edu.utn.frc.tup.piii.dtos.game.action;

import ar.edu.utn.frc.tup.piii.services.game.action.AttachEnergy;
import ar.edu.utn.frc.tup.piii.services.game.action.AttachTool;
import ar.edu.utn.frc.tup.piii.services.game.action.DeclareAttack;
import ar.edu.utn.frc.tup.piii.services.game.action.DrawCard;
import ar.edu.utn.frc.tup.piii.services.game.action.EndTurn;
import ar.edu.utn.frc.tup.piii.services.game.action.EvolvePokemon;
import ar.edu.utn.frc.tup.piii.services.game.action.PlayBasicPokemon;
import ar.edu.utn.frc.tup.piii.services.game.action.PlayItem;
import ar.edu.utn.frc.tup.piii.services.game.action.PlayStadium;
import ar.edu.utn.frc.tup.piii.services.game.action.PlaySupporter;
import ar.edu.utn.frc.tup.piii.services.game.action.Retreat;
import ar.edu.utn.frc.tup.piii.services.game.action.UseAbility;
import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.InvalidTypeIdException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GameActionRequestTest {

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());
    }

    @Test
    void drawCard_deserializesAndConverts() throws Exception {
        String json = "{\"type\":\"DRAW_CARD\"}";
        GameActionRequest request = objectMapper.readValue(json, GameActionRequest.class);
        assertInstanceOf(DrawCardRequest.class, request);
        assertEquals(GameActionType.DRAW_CARD, request.getType());
        DrawCard action = (DrawCard) request.toAction();
        assertNotNull(action);
    }

    @Test
    void playBasicPokemon_deserializesAndConverts() throws Exception {
        String json = "{\"type\":\"PLAY_BASIC_POKEMON\",\"cardId\":\"xy1-1\"}";
        GameActionRequest request = objectMapper.readValue(json, GameActionRequest.class);
        assertInstanceOf(PlayBasicPokemonRequest.class, request);
        assertEquals("xy1-1", ((PlayBasicPokemonRequest) request).getCardId());
        PlayBasicPokemon action = (PlayBasicPokemon) request.toAction();
        assertEquals("xy1-1", action.cardId());
    }

    @Test
    void attachEnergy_deserializesAndConverts() throws Exception {
        String json = "{\"type\":\"ATTACH_ENERGY\",\"energyCardId\":\"xy1-4\",\"targetPokemonId\":42}";
        GameActionRequest request = objectMapper.readValue(json, GameActionRequest.class);
        assertInstanceOf(AttachEnergyRequest.class, request);
        AttachEnergyRequest r = (AttachEnergyRequest) request;
        assertEquals("xy1-4", r.getEnergyCardId());
        assertEquals(42L, r.getTargetPokemonId());
        AttachEnergy action = r.toAction();
        assertEquals("xy1-4", action.energyCardId());
        assertEquals(42L, action.targetPokemonId());
    }

    @Test
    void playItem_deserializesAndConverts() throws Exception {
        String json = "{\"type\":\"PLAY_ITEM\",\"cardId\":\"xy1-99\",\"targetPokemonId\":null}";
        GameActionRequest request = objectMapper.readValue(json, GameActionRequest.class);
        assertInstanceOf(PlayItemRequest.class, request);
        PlayItemRequest r = (PlayItemRequest) request;
        assertEquals("xy1-99", r.getCardId());
        assertNull(r.getTargetPokemonId());
        PlayItem action = r.toAction();
        assertEquals("xy1-99", action.cardId());
        assertNull(action.targetPokemonId());
    }

    @Test
    void playItem_withTarget_deserializesAndConverts() throws Exception {
        String json = "{\"type\":\"PLAY_ITEM\",\"cardId\":\"xy1-99\",\"targetPokemonId\":7}";
        GameActionRequest request = objectMapper.readValue(json, GameActionRequest.class);
        assertInstanceOf(PlayItemRequest.class, request);
        PlayItemRequest r = (PlayItemRequest) request;
        assertEquals(7L, r.getTargetPokemonId());
        assertEquals(7L, r.toAction().targetPokemonId());
    }

    @Test
    void playSupporter_deserializesAndConverts() throws Exception {
        String json = "{\"type\":\"PLAY_SUPPORTER\",\"cardId\":\"xy1-100\"}";
        GameActionRequest request = objectMapper.readValue(json, GameActionRequest.class);
        assertInstanceOf(PlaySupporterRequest.class, request);
        assertEquals("xy1-100", ((PlaySupporterRequest) request).getCardId());
        PlaySupporter action = (PlaySupporter) request.toAction();
        assertEquals("xy1-100", action.cardId());
    }

    @Test
    void playStadium_deserializesAndConverts() throws Exception {
        String json = "{\"type\":\"PLAY_STADIUM\",\"cardId\":\"xy1-101\"}";
        GameActionRequest request = objectMapper.readValue(json, GameActionRequest.class);
        assertInstanceOf(PlayStadiumRequest.class, request);
        assertEquals("xy1-101", ((PlayStadiumRequest) request).getCardId());
        assertEquals("xy1-101", ((PlayStadium) request.toAction()).cardId());
    }

    @Test
    void attachTool_deserializesAndConverts() throws Exception {
        String json = "{\"type\":\"ATTACH_TOOL\",\"cardId\":\"xy1-102\",\"targetPokemonId\":15}";
        GameActionRequest request = objectMapper.readValue(json, GameActionRequest.class);
        assertInstanceOf(AttachToolRequest.class, request);
        AttachToolRequest r = (AttachToolRequest) request;
        assertEquals("xy1-102", r.getCardId());
        assertEquals(15L, r.getTargetPokemonId());
        AttachTool action = r.toAction();
        assertEquals("xy1-102", action.cardId());
        assertEquals(15L, action.targetPokemonId());
    }

    @Test
    void retreat_deserializesAndConverts() throws Exception {
        String json = "{\"type\":\"RETREAT\",\"replacementPokemonId\":3}";
        GameActionRequest request = objectMapper.readValue(json, GameActionRequest.class);
        assertInstanceOf(RetreatRequest.class, request);
        assertEquals(3L, ((RetreatRequest) request).getReplacementPokemonId());
        assertEquals(3L, ((Retreat) request.toAction()).replacementPokemonId());
    }

    @Test
    void useAbility_deserializesAndConverts() throws Exception {
        String json = "{\"type\":\"USE_ABILITY\",\"pokemonId\":10,\"abilityIndex\":1}";
        GameActionRequest request = objectMapper.readValue(json, GameActionRequest.class);
        assertInstanceOf(UseAbilityRequest.class, request);
        UseAbilityRequest r = (UseAbilityRequest) request;
        assertEquals(10L, r.getPokemonId());
        assertEquals(1, r.getAbilityIndex());
        UseAbility action = r.toAction();
        assertEquals(10L, action.pokemonId());
        assertEquals(1, action.abilityIndex());
    }

    @Test
    void declareAttack_deserializesAndConverts() throws Exception {
        String json = "{\"type\":\"DECLARE_ATTACK\",\"attackIndex\":0}";
        GameActionRequest request = objectMapper.readValue(json, GameActionRequest.class);
        assertInstanceOf(DeclareAttackRequest.class, request);
        assertEquals(0, ((DeclareAttackRequest) request).getAttackIndex());
        assertEquals(0, ((DeclareAttack) request.toAction()).attackIndex());
    }

    @Test
    void endTurn_deserializesAndConverts() throws Exception {
        String json = "{\"type\":\"END_TURN\"}";
        GameActionRequest request = objectMapper.readValue(json, GameActionRequest.class);
        assertInstanceOf(EndTurnRequest.class, request);
        assertEquals(GameActionType.END_TURN, request.getType());
        EndTurn action = (EndTurn) request.toAction();
        assertNotNull(action);
    }

    @Test
    void evolvePokemon_deserializesAndConverts() throws Exception {
        String json = "{\"type\":\"EVOLVE_POKEMON\",\"cardId\":\"xy1-2\",\"targetPokemonId\":10}";
        GameActionRequest request = objectMapper.readValue(json, GameActionRequest.class);
        assertInstanceOf(EvolvePokemonRequest.class, request);
        EvolvePokemonRequest r = (EvolvePokemonRequest) request;
        assertEquals("xy1-2", r.getCardId());
        assertEquals(10L, r.getTargetPokemonId());
        EvolvePokemon action = r.toAction();
        assertEquals("xy1-2", action.cardId());
        assertEquals(10L, action.targetPokemonId());
    }

    @Test
    void unknownType_throwsException() {
        String json = "{\"type\":\"INVALID\"}";
        assertThrows(InvalidTypeIdException.class, () ->
                objectMapper.readValue(json, GameActionRequest.class));
    }
}
