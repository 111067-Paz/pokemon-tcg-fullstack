package ar.edu.utn.frc.tup.piii.services.game.action;

public record DeclareAttack(int attackIndex, Long targetPokemonId, Integer chosenAttackIndex, Boolean chooseOption) implements GameAction {

    public DeclareAttack(int attackIndex) {
        this(attackIndex, null, null, null);
    }

    public DeclareAttack(int attackIndex, Long targetPokemonId) {
        this(attackIndex, targetPokemonId, null, null);
    }

    public DeclareAttack(int attackIndex, Long targetPokemonId, Integer chosenAttackIndex) {
        this(attackIndex, targetPokemonId, chosenAttackIndex, null);
    }
}
