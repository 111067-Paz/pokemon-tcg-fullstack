package ar.edu.utn.frc.tup.piii.dtos.game.action;

import ar.edu.utn.frc.tup.piii.services.game.action.DeclareAttack;

import ar.edu.utn.frc.tup.piii.enums.GameActionType;

public final class DeclareAttackRequest extends GameActionRequest {

    private int attackIndex;
    private Long targetPokemonId;
    private Integer chosenAttackIndex;

    private Boolean chooseOption;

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

    public DeclareAttackRequest(int attackIndex, Long targetPokemonId, Integer chosenAttackIndex) {
        this(attackIndex, targetPokemonId);
        this.chosenAttackIndex = chosenAttackIndex;
    }

    public DeclareAttackRequest(int attackIndex, Long targetPokemonId, Integer chosenAttackIndex, Boolean chooseOption) {
        this(attackIndex, targetPokemonId, chosenAttackIndex);
        this.chooseOption = chooseOption;
    }

    public int getAttackIndex() {
        return attackIndex;
    }

    public Long getTargetPokemonId() {
        return targetPokemonId;
    }

    public Integer getChosenAttackIndex() {
        return chosenAttackIndex;
    }

    public Boolean getChooseOption() {
        return chooseOption;
    }

    @Override
    public DeclareAttack toAction() {
        return new DeclareAttack(attackIndex, targetPokemonId, chosenAttackIndex, chooseOption);
    }
}
