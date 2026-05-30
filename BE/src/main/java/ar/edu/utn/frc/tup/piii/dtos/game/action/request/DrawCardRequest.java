package ar.edu.utn.frc.tup.piii.dtos.game.action.request;

import ar.edu.utn.frc.tup.piii.dtos.game.action.DrawCard;
import ar.edu.utn.frc.tup.piii.enums.GameActionType;

public final class DrawCardRequest extends GameActionRequest {

    public DrawCardRequest() {
        super(GameActionType.DRAW_CARD);
    }

    @Override
    public DrawCard toAction() {
        return new DrawCard();
    }
}
