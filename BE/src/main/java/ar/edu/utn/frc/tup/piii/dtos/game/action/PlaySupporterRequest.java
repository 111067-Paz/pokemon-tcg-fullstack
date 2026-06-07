package ar.edu.utn.frc.tup.piii.dtos.game.action;

import ar.edu.utn.frc.tup.piii.services.game.action.PlaySupporter;
import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import java.util.UUID;

public final class PlaySupporterRequest extends GameActionRequest {

    private UUID cardId;

    public PlaySupporterRequest() {
        super(GameActionType.PLAY_SUPPORTER);
    }

    public PlaySupporterRequest(UUID cardId) {
        this();
        this.cardId = cardId;
    }

    public UUID getCardId() {
        return cardId;
    }

    @Override
    public PlaySupporter toAction() {
        return new PlaySupporter(cardId != null ? cardId.toString() : null);
    }
}
