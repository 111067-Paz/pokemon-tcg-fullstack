package ar.edu.utn.frc.tup.piii.services.game.action;

public record DeclareAttack(int attackIndex, Long targetPokemonId) implements GameAction {

    public DeclareAttack(int attackIndex) {
        this(attackIndex, null);
    }
}
