package ar.edu.utn.frc.tup.piii.dtos.game.action;

import ar.edu.utn.frc.tup.piii.services.game.action.PlaySupporter;
import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import java.util.UUID;

public final class PlaySupporterRequest extends GameActionRequest {

    private UUID cardId;
    private Long targetPokemonId;

    public PlaySupporterRequest() {
        super(GameActionType.PLAY_SUPPORTER);
    }

    public PlaySupporterRequest(UUID cardId) {
        this();
        this.cardId = cardId;
    }

    public PlaySupporterRequest(UUID cardId, Long targetPokemonId) {
        this(cardId);
        this.targetPokemonId = targetPokemonId;
    }

    public UUID getCardId() {
        return cardId;
    }

    public void setCardId(UUID cardId) {
        this.cardId = cardId;
    }

    public Long getTargetPokemonId() {
        return targetPokemonId;
    }

    public void setTargetPokemonId(Long targetPokemonId) {
        this.targetPokemonId = targetPokemonId;
    }

    @Override
    public PlaySupporter toAction() {
        return new PlaySupporter(
            cardId != null ? cardId.toString() : null,
            targetPokemonId
        );
    }
}
