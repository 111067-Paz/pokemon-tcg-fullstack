package ar.edu.utn.frc.tup.piii.dtos.game.action;

public record AttachEnergy(String energyCardId, Long targetPokemonId) implements GameAction {
}
