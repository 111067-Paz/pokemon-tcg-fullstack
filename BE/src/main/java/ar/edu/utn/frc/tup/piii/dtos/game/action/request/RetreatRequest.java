package ar.edu.utn.frc.tup.piii.dtos.game.action.request;

import ar.edu.utn.frc.tup.piii.dtos.game.action.Retreat;
import ar.edu.utn.frc.tup.piii.enums.GameActionType;

public final class RetreatRequest extends GameActionRequest {

    private Long replacementPokemonId;

    public RetreatRequest() {
        super(GameActionType.RETREAT);
    }

    public RetreatRequest(Long replacementPokemonId) {
        this();
        this.replacementPokemonId = replacementPokemonId;
    }

    public Long getReplacementPokemonId() {
        return replacementPokemonId;
    }

    @Override
    public Retreat toAction() {
        return new Retreat(replacementPokemonId);
    }
}
