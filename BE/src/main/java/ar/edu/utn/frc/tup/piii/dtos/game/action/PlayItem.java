package ar.edu.utn.frc.tup.piii.dtos.game.action;

public record PlayItem(String cardId, Long targetPokemonId) implements GameAction {
}
