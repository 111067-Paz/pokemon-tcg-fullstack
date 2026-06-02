package ar.edu.utn.frc.tup.piii.dtos.game.action.request;

import ar.edu.utn.frc.tup.piii.dtos.game.action.EndTurn;
import ar.edu.utn.frc.tup.piii.enums.GameActionType;

public final class EndTurnRequest extends GameActionRequest {

    public EndTurnRequest() {
        super(GameActionType.END_TURN);
    }

    @Override
    public EndTurn toAction() {
        return new EndTurn();
    }
}
