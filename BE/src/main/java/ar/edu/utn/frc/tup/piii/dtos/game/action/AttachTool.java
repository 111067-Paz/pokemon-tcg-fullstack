package ar.edu.utn.frc.tup.piii.dtos.game.action;

public record AttachTool(String cardId, Long targetPokemonId) implements GameAction {
}
