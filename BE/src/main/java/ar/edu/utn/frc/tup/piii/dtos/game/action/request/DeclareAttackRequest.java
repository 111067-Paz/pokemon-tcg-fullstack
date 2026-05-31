package ar.edu.utn.frc.tup.piii.dtos.game.action.request;

import ar.edu.utn.frc.tup.piii.dtos.game.action.DeclareAttack;
import ar.edu.utn.frc.tup.piii.enums.GameActionType;

public final class DeclareAttackRequest extends GameActionRequest {

    private int attackIndex;

    public DeclareAttackRequest() {
        super(GameActionType.DECLARE_ATTACK);
    }

    public DeclareAttackRequest(int attackIndex) {
        this();
        this.attackIndex = attackIndex;
    }

    public int getAttackIndex() {
        return attackIndex;
    }

    @Override
    public DeclareAttack toAction() {
        return new DeclareAttack(attackIndex);
    }
}
