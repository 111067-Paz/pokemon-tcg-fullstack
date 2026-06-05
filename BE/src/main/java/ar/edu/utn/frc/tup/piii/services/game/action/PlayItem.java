package ar.edu.utn.frc.tup.piii.services.game.action;

public record PlayItem(String cardId, Long targetPokemonId) implements GameAction {
}
