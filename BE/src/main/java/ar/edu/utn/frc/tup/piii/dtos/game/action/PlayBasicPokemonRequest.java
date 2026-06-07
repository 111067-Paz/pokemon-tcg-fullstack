package ar.edu.utn.frc.tup.piii.dtos.game.action;

import ar.edu.utn.frc.tup.piii.services.game.action.PlayBasicPokemon;
import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import java.util.UUID;

public final class PlayBasicPokemonRequest extends GameActionRequest {

    private UUID cardId;

    public PlayBasicPokemonRequest() {
        super(GameActionType.PLAY_BASIC_POKEMON);
    }

    public PlayBasicPokemonRequest(UUID cardId) {
        this();
        this.cardId = cardId;
    }

    public UUID getCardId() {
        return cardId;
    }

    @Override
    public PlayBasicPokemon toAction() {
        return new PlayBasicPokemon(cardId != null ? cardId.toString() : null);
    }
}
