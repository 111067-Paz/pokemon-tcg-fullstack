package ar.edu.utn.frc.tup.piii.services.game.action;

public record EvolvePokemon(String cardId, Long targetPokemonId) implements GameAction {
}
