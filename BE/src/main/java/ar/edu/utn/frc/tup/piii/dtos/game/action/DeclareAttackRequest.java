package ar.edu.utn.frc.tup.piii.dtos.game.action;

import ar.edu.utn.frc.tup.piii.services.game.action.DeclareAttack;

import ar.edu.utn.frc.tup.piii.enums.GameActionType;

public final class DeclareAttackRequest extends GameActionRequest {

    private int attackIndex;
    private Long targetPokemonId;

    public DeclareAttackRequest() {
        super(GameActionType.DECLARE_ATTACK);
    }

    public DeclareAttackRequest(int attackIndex) {
        this();
        this.attackIndex = attackIndex;
    }

    public DeclareAttackRequest(int attackIndex, Long targetPokemonId) {
        this(attackIndex);
        this.targetPokemonId = targetPokemonId;
    }

    public int getAttackIndex() {
        return attackIndex;
    }

    public Long getTargetPokemonId() {
        return targetPokemonId;
    }

    @Override
    public DeclareAttack toAction() {
        return new DeclareAttack(attackIndex, targetPokemonId);
    }
}
