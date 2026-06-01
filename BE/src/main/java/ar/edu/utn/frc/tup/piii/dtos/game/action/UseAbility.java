package ar.edu.utn.frc.tup.piii.dtos.game.action;

public record UseAbility(Long pokemonId, int abilityIndex) implements GameAction {
}
