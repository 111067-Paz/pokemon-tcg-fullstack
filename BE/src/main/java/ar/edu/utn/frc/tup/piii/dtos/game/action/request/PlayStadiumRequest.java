package ar.edu.utn.frc.tup.piii.dtos.game.action.request;

import ar.edu.utn.frc.tup.piii.dtos.game.action.PlayStadium;
import ar.edu.utn.frc.tup.piii.enums.GameActionType;

public final class PlayStadiumRequest extends GameActionRequest {

    private String cardId;

    public PlayStadiumRequest() {
        super(GameActionType.PLAY_STADIUM);
    }

    public PlayStadiumRequest(String cardId) {
        this();
        this.cardId = cardId;
    }

    public String getCardId() {
        return cardId;
    }

    @Override
    public PlayStadium toAction() {
        return new PlayStadium(cardId);
    }
}
