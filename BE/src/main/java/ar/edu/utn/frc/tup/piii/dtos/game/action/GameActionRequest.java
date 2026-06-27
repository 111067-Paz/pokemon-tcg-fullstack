package ar.edu.utn.frc.tup.piii.dtos.game.action;

import ar.edu.utn.frc.tup.piii.services.game.action.GameAction;
import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.EqualsAndHashCode;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = DrawCardRequest.class, name = "DRAW_CARD"),
        @JsonSubTypes.Type(value = PlayBasicPokemonRequest.class, name = "PLAY_BASIC_POKEMON"),
        @JsonSubTypes.Type(value = AttachEnergyRequest.class, name = "ATTACH_ENERGY"),
        @JsonSubTypes.Type(value = PlayItemRequest.class, name = "PLAY_ITEM"),
        @JsonSubTypes.Type(value = PlaySupporterRequest.class, name = "PLAY_SUPPORTER"),
        @JsonSubTypes.Type(value = PlayStadiumRequest.class, name = "PLAY_STADIUM"),
        @JsonSubTypes.Type(value = AttachToolRequest.class, name = "ATTACH_TOOL"),
        @JsonSubTypes.Type(value = RetreatPokemonRequest.class, name = "RETREAT"),
        @JsonSubTypes.Type(value = UseAbilityRequest.class, name = "USE_ABILITY"),
        @JsonSubTypes.Type(value = DeclareAttackRequest.class, name = "DECLARE_ATTACK"),
        @JsonSubTypes.Type(value = EndTurnRequest.class, name = "END_TURN"),
        @JsonSubTypes.Type(value = EvolvePokemonRequest.class, name = "EVOLVE_POKEMON"),
        @JsonSubTypes.Type(value = ResolveMulliganRequest.class, name = "MULLIGAN_DECISION"),
        @JsonSubTypes.Type(value = SetupPlacementRequest.class, name = "SETUP_PLACEMENT"),
        @JsonSubTypes.Type(value = SurrenderRequest.class, name = "SURRENDER")
})
@Schema(
        description = "Abstract class representing a game action request sent by the client",
        oneOf = {
                DrawCardRequest.class,
                PlayBasicPokemonRequest.class,
                AttachEnergyRequest.class,
                PlayItemRequest.class,
                PlaySupporterRequest.class,
                PlayStadiumRequest.class,
                AttachToolRequest.class,
                RetreatPokemonRequest.class,
                UseAbilityRequest.class,
                DeclareAttackRequest.class,
                EndTurnRequest.class,
                EvolvePokemonRequest.class,
                ResolveMulliganRequest.class,
                SetupPlacementRequest.class,
                SurrenderRequest.class
        }
)
@EqualsAndHashCode
public abstract sealed class GameActionRequest
        permits DrawCardRequest, PlayBasicPokemonRequest, AttachEnergyRequest,
        PlayItemRequest, PlaySupporterRequest, PlayStadiumRequest,
        AttachToolRequest, RetreatPokemonRequest, UseAbilityRequest,
        DeclareAttackRequest, EndTurnRequest, EvolvePokemonRequest, ResolveMulliganRequest,
        SetupPlacementRequest, SurrenderRequest {

    private GameActionType type;

    protected GameActionRequest(GameActionType type) {
        this.type = type;
    }

    public GameActionType getType() {
        return type;
    }

    public abstract GameAction toAction();
}
