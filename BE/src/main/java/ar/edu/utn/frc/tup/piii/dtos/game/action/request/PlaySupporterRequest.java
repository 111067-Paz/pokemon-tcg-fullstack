package ar.edu.utn.frc.tup.piii.dtos.game.action.request;

import ar.edu.utn.frc.tup.piii.dtos.game.action.PlaySupporter;
import ar.edu.utn.frc.tup.piii.enums.GameActionType;

public final class PlaySupporterRequest extends GameActionRequest {

    private String cardId;

    public PlaySupporterRequest() {
        super(GameActionType.PLAY_SUPPORTER);
    }

    public PlaySupporterRequest(String cardId) {
        this();
        this.cardId = cardId;
    }

    public String getCardId() {
        return cardId;
    }

    @Override
    public PlaySupporter toAction() {
        return new PlaySupporter(cardId);
    }
}
