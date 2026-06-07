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
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class GameActionRequestTest {

    private ObjectMapper objectMapper;
    private static final String VALID_UUID_1 = "123e4567-e89b-12d3-a456-426614174000";
    private static final String VALID_UUID_2 = "987f6543-e21b-32d1-b654-246614174000";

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
        String json = String.format("{\"type\":\"PLAY_BASIC_POKEMON\",\"cardId\":\"%s\"}", VALID_UUID_1);
        GameActionRequest request = objectMapper.readValue(json, GameActionRequest.class);
        assertInstanceOf(PlayBasicPokemonRequest.class, request);
        assertEquals(UUID.fromString(VALID_UUID_1), ((PlayBasicPokemonRequest) request).getCardId());
        PlayBasicPokemon action = (PlayBasicPokemon) request.toAction();
        assertEquals(VALID_UUID_1, action.cardId());
    }

    @Test
    void attachEnergy_deserializesAndConverts() throws Exception {
        String json = String.format("{\"type\":\"ATTACH_ENERGY\",\"energyCardId\":\"%s\",\"targetPokemonId\":42}", VALID_UUID_1);
        GameActionRequest request = objectMapper.readValue(json, GameActionRequest.class);
        assertInstanceOf(AttachEnergyRequest.class, request);
        AttachEnergyRequest r = (AttachEnergyRequest) request;
        assertEquals(UUID.fromString(VALID_UUID_1), r.getEnergyCardId());
        assertEquals(42L, r.getTargetPokemonId());
        AttachEnergy action = r.toAction();
        assertEquals(VALID_UUID_1, action.energyCardId());
        assertEquals(42L, action.targetPokemonId());
    }

    @Test
    void playItem_deserializesAndConverts() throws Exception {
        String json = String.format("{\"type\":\"PLAY_ITEM\",\"cardId\":\"%s\",\"targetPokemonId\":null}", VALID_UUID_1);
        GameActionRequest request = objectMapper.readValue(json, GameActionRequest.class);
        assertInstanceOf(PlayItemRequest.class, request);
        PlayItemRequest r = (PlayItemRequest) request;
        assertEquals(UUID.fromString(VALID_UUID_1), r.getCardId());
        assertNull(r.getTargetPokemonId());
        PlayItem action = r.toAction();
        assertEquals(VALID_UUID_1, action.cardId());
        assertNull(action.targetPokemonId());
    }

    @Test
    void playItem_withTarget_deserializesAndConverts() throws Exception {
        String json = String.format("{\"type\":\"PLAY_ITEM\",\"cardId\":\"%s\",\"targetPokemonId\":7}", VALID_UUID_1);
        GameActionRequest request = objectMapper.readValue(json, GameActionRequest.class);
        assertInstanceOf(PlayItemRequest.class, request);
        PlayItemRequest r = (PlayItemRequest) request;
        assertEquals(7L, r.getTargetPokemonId());
        assertEquals(7L, r.toAction().targetPokemonId());
    }

    @Test
    void playSupporter_deserializesAndConverts() throws Exception {
        String json = String.format("{\"type\":\"PLAY_SUPPORTER\",\"cardId\":\"%s\"}", VALID_UUID_1);
        GameActionRequest request = objectMapper.readValue(json, GameActionRequest.class);
        assertInstanceOf(PlaySupporterRequest.class, request);
        assertEquals(UUID.fromString(VALID_UUID_1), ((PlaySupporterRequest) request).getCardId());
        PlaySupporter action = (PlaySupporter) request.toAction();
        assertEquals(VALID_UUID_1, action.cardId());
    }

    @Test
    void playStadium_deserializesAndConverts() throws Exception {
        String json = String.format("{\"type\":\"PLAY_STADIUM\",\"cardId\":\"%s\"}", VALID_UUID_1);
        GameActionRequest request = objectMapper.readValue(json, GameActionRequest.class);
        assertInstanceOf(PlayStadiumRequest.class, request);
        assertEquals(UUID.fromString(VALID_UUID_1), ((PlayStadiumRequest) request).getCardId());
        assertEquals(VALID_UUID_1, ((PlayStadium) request.toAction()).cardId());
    }

    @Test
    void attachTool_deserializesAndConverts() throws Exception {
        String json = String.format("{\"type\":\"ATTACH_TOOL\",\"cardId\":\"%s\",\"targetPokemonId\":15}", VALID_UUID_1);
        GameActionRequest request = objectMapper.readValue(json, GameActionRequest.class);
        assertInstanceOf(AttachToolRequest.class, request);
        AttachToolRequest r = (AttachToolRequest) request;
        assertEquals(UUID.fromString(VALID_UUID_1), r.getCardId());
        assertEquals(15L, r.getTargetPokemonId());
        AttachTool action = r.toAction();
        assertEquals(VALID_UUID_1, action.cardId());
        assertEquals(15L, action.targetPokemonId());
    }

    @Test
    void retreat_deserializesAndConverts() throws Exception {
        String json = "{\"type\":\"RETREAT\",\"replacementPokemonId\":3}";
        GameActionRequest request = objectMapper.readValue(json, GameActionRequest.class);
        assertInstanceOf(RetreatPokemonRequest.class, request);
        assertEquals(3L, ((RetreatPokemonRequest) request).getReplacementPokemonId());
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
        String json = String.format("{\"type\":\"EVOLVE_POKEMON\",\"cardId\":\"%s\",\"targetPokemonId\":10}", VALID_UUID_1);
        GameActionRequest request = objectMapper.readValue(json, GameActionRequest.class);
        assertInstanceOf(EvolvePokemonRequest.class, request);
        EvolvePokemonRequest r = (EvolvePokemonRequest) request;
        assertEquals(UUID.fromString(VALID_UUID_1), r.getCardId());
        assertEquals(10L, r.getTargetPokemonId());
        EvolvePokemon action = r.toAction();
        assertEquals(VALID_UUID_1, action.cardId());
        assertEquals(10L, action.targetPokemonId());
    }

    @Test
    void unknownType_throwsException() {
        String json = "{\"type\":\"INVALID\"}";
        assertThrows(InvalidTypeIdException.class, () ->
                objectMapper.readValue(json, GameActionRequest.class));
    }

    @Test
    void missingType_throwsException() {
        String json = String.format("{\"cardId\":\"%s\"}", VALID_UUID_1);
        assertThrows(InvalidTypeIdException.class, () ->
                objectMapper.readValue(json, GameActionRequest.class));
    }

    @Test
    void invalidUuidFormat_throwsException() {
        String json = "{\"type\":\"PLAY_BASIC_POKEMON\",\"cardId\":\"invalid-uuid\"}";
        assertThrows(com.fasterxml.jackson.databind.exc.InvalidFormatException.class, () ->
                objectMapper.readValue(json, GameActionRequest.class));
    }
}
