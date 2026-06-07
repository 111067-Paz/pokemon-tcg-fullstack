package ar.edu.utn.frc.tup.piii.dtos.game.action;

import ar.edu.utn.frc.tup.piii.services.game.action.PlayStadium;
import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import java.util.UUID;

public final class PlayStadiumRequest extends GameActionRequest {

    private UUID cardId;

    public PlayStadiumRequest() {
        super(GameActionType.PLAY_STADIUM);
    }

    public PlayStadiumRequest(UUID cardId) {
        this();
        this.cardId = cardId;
    }

    public UUID getCardId() {
        return cardId;
    }

    @Override
    public PlayStadium toAction() {
        return new PlayStadium(cardId != null ? cardId.toString() : null);
    }
}
