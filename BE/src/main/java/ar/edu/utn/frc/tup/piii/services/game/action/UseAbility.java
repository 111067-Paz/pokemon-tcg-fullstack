package ar.edu.utn.frc.tup.piii.services.game.action;

public record UseAbility(
        Long pokemonId,
        int abilityIndex,
        Long sourcePokemonId,
        Long targetPokemonId
) implements GameAction {

    public UseAbility(Long pokemonId, int abilityIndex) {
        this(pokemonId, abilityIndex, null, null);
    }
}
