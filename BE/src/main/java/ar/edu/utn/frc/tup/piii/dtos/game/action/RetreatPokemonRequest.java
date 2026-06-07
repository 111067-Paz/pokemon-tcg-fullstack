package ar.edu.utn.frc.tup.piii.dtos.game.action;

import ar.edu.utn.frc.tup.piii.services.game.action.Retreat;

import ar.edu.utn.frc.tup.piii.enums.GameActionType;

public final class RetreatPokemonRequest extends GameActionRequest {

    private Long replacementPokemonId;

    public RetreatPokemonRequest() {
        super(GameActionType.RETREAT);
    }

    public RetreatPokemonRequest(Long replacementPokemonId) {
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
