package ar.edu.utn.frc.tup.piii.dtos.game.action;

import ar.edu.utn.frc.tup.piii.services.game.action.Surrender;

import ar.edu.utn.frc.tup.piii.enums.GameActionType;

public final class SurrenderRequest extends GameActionRequest {

    public SurrenderRequest() {
        super(GameActionType.SURRENDER);
    }

    @Override
    public Surrender toAction() {
        return new Surrender();
    }
}
