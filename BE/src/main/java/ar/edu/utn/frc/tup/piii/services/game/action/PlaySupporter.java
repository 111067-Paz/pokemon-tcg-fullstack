package ar.edu.utn.frc.tup.piii.services.game.action;

public record PlaySupporter(String cardId, Long targetPokemonId) implements GameAction {
    public PlaySupporter(String cardId) {
        this(cardId, null);
    }
}
