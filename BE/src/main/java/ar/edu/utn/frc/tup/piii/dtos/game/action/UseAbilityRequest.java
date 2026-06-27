package ar.edu.utn.frc.tup.piii.dtos.game.action;

import ar.edu.utn.frc.tup.piii.services.game.action.UseAbility;

import ar.edu.utn.frc.tup.piii.enums.GameActionType;

public final class UseAbilityRequest extends GameActionRequest {

    private Long pokemonId;
    private int abilityIndex;
    private Long sourcePokemonId;
    private Long targetPokemonId;

    public UseAbilityRequest() {
        super(GameActionType.USE_ABILITY);
    }

    public UseAbilityRequest(Long pokemonId, int abilityIndex) {
        this();
        this.pokemonId = pokemonId;
        this.abilityIndex = abilityIndex;
    }

    public UseAbilityRequest(Long pokemonId, int abilityIndex, Long sourcePokemonId, Long targetPokemonId) {
        this();
        this.pokemonId = pokemonId;
        this.abilityIndex = abilityIndex;
        this.sourcePokemonId = sourcePokemonId;
        this.targetPokemonId = targetPokemonId;
    }

    public Long getPokemonId() {
        return pokemonId;
    }

    public int getAbilityIndex() {
        return abilityIndex;
    }

    public Long getSourcePokemonId() {
        return sourcePokemonId;
    }

    public Long getTargetPokemonId() {
        return targetPokemonId;
    }

    @Override
    public UseAbility toAction() {
        return new UseAbility(pokemonId, abilityIndex, sourcePokemonId, targetPokemonId);
    }
}
