package ar.edu.utn.frc.tup.piii.dtos.game.action.request;

import ar.edu.utn.frc.tup.piii.dtos.game.action.UseAbility;
import ar.edu.utn.frc.tup.piii.enums.GameActionType;

public final class UseAbilityRequest extends GameActionRequest {

    private Long pokemonId;
    private int abilityIndex;

    public UseAbilityRequest() {
        super(GameActionType.USE_ABILITY);
    }

    public UseAbilityRequest(Long pokemonId, int abilityIndex) {
        this();
        this.pokemonId = pokemonId;
        this.abilityIndex = abilityIndex;
    }

    public Long getPokemonId() {
        return pokemonId;
    }

    public int getAbilityIndex() {
        return abilityIndex;
    }

    @Override
    public UseAbility toAction() {
        return new UseAbility(pokemonId, abilityIndex);
    }
}
