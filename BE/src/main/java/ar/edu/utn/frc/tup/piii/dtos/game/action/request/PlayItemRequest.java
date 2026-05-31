package ar.edu.utn.frc.tup.piii.dtos.game.action.request;

import ar.edu.utn.frc.tup.piii.dtos.game.action.PlayItem;
import ar.edu.utn.frc.tup.piii.enums.GameActionType;

public final class PlayItemRequest extends GameActionRequest {

    private String cardId;
    private Long targetPokemonId;

    public PlayItemRequest() {
        super(GameActionType.PLAY_ITEM);
    }

    public PlayItemRequest(String cardId, Long targetPokemonId) {
        this();
        this.cardId = cardId;
        this.targetPokemonId = targetPokemonId;
    }

    public String getCardId() {
        return cardId;
    }

    public Long getTargetPokemonId() {
        return targetPokemonId;
    }

    @Override
    public PlayItem toAction() {
        return new PlayItem(cardId, targetPokemonId);
    }
}
