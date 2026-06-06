package ar.edu.utn.frc.tup.piii.dtos.game.action;

import ar.edu.utn.frc.tup.piii.services.game.action.GameAction;
import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = DrawCardRequest.class, name = "DRAW_CARD"),
        @JsonSubTypes.Type(value = PlayBasicPokemonRequest.class, name = "PLAY_BASIC_POKEMON"),
        @JsonSubTypes.Type(value = AttachEnergyRequest.class, name = "ATTACH_ENERGY"),
        @JsonSubTypes.Type(value = PlayItemRequest.class, name = "PLAY_ITEM"),
        @JsonSubTypes.Type(value = PlaySupporterRequest.class, name = "PLAY_SUPPORTER"),
        @JsonSubTypes.Type(value = PlayStadiumRequest.class, name = "PLAY_STADIUM"),
        @JsonSubTypes.Type(value = AttachToolRequest.class, name = "ATTACH_TOOL"),
        @JsonSubTypes.Type(value = RetreatRequest.class, name = "RETREAT"),
        @JsonSubTypes.Type(value = UseAbilityRequest.class, name = "USE_ABILITY"),
        @JsonSubTypes.Type(value = DeclareAttackRequest.class, name = "DECLARE_ATTACK"),
        @JsonSubTypes.Type(value = EndTurnRequest.class, name = "END_TURN"),
        @JsonSubTypes.Type(value = EvolvePokemonRequest.class, name = "EVOLVE_POKEMON")
})
public abstract sealed class GameActionRequest
        permits DrawCardRequest, PlayBasicPokemonRequest, AttachEnergyRequest,
        PlayItemRequest, PlaySupporterRequest, PlayStadiumRequest,
        AttachToolRequest, RetreatRequest, UseAbilityRequest,
        DeclareAttackRequest, EndTurnRequest, EvolvePokemonRequest {

    private GameActionType type;

    protected GameActionRequest(GameActionType type) {
        this.type = type;
    }

    public GameActionType getType() {
        return type;
    }

    public abstract GameAction toAction();
}
