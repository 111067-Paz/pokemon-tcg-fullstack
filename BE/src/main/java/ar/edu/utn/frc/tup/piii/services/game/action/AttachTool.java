package ar.edu.utn.frc.tup.piii.services.game.action;

public record AttachTool(String cardId, Long targetPokemonId) implements GameAction {
}
