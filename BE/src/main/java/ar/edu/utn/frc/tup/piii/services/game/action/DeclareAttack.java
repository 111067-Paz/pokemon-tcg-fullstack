package ar.edu.utn.frc.tup.piii.services.game.action;

import java.util.List;

public record DeclareAttack(int attackIndex, Long targetPokemonId, Integer chosenAttackIndex, Boolean chooseOption, List<Long> targetPokemonIds) implements GameAction {

    public DeclareAttack(int attackIndex) {
        this(attackIndex, null, null, null, null);
    }

    public DeclareAttack(int attackIndex, Long targetPokemonId) {
        this(attackIndex, targetPokemonId, null, null, null);
    }

    public DeclareAttack(int attackIndex, Long targetPokemonId, Integer chosenAttackIndex) {
        this(attackIndex, targetPokemonId, chosenAttackIndex, null, null);
    }

    public DeclareAttack(int attackIndex, Long targetPokemonId, Integer chosenAttackIndex, Boolean chooseOption) {
        this(attackIndex, targetPokemonId, chosenAttackIndex, chooseOption, null);
    }
}
