package ar.edu.utn.frc.tup.piii.dtos.game.action;

import ar.edu.utn.frc.tup.piii.services.game.action.PlayItem;
import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import java.util.UUID;

public final class PlayItemRequest extends GameActionRequest {

    private UUID cardId;
    private Long targetPokemonId;

    public PlayItemRequest() {
        super(GameActionType.PLAY_ITEM);
    }

    public PlayItemRequest(UUID cardId, Long targetPokemonId) {
        this();
        this.cardId = cardId;
        this.targetPokemonId = targetPokemonId;
    }

    public UUID getCardId() {
        return cardId;
    }

    public Long getTargetPokemonId() {
        return targetPokemonId;
    }

    @Override
    public PlayItem toAction() {
        return new PlayItem(cardId != null ? cardId.toString() : null, targetPokemonId);
    }
}
