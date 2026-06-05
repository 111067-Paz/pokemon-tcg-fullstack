package ar.edu.utn.frc.tup.piii.services.game.action;

public record AttachEnergy(String energyCardId, Long targetPokemonId) implements GameAction {
}
