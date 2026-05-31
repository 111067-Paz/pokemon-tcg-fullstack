package ar.edu.utn.frc.tup.piii.dtos.game.action.request;

import ar.edu.utn.frc.tup.piii.dtos.game.action.PlayBasicPokemon;
import ar.edu.utn.frc.tup.piii.enums.GameActionType;

public final class PlayBasicPokemonRequest extends GameActionRequest {

    private String cardId;

    public PlayBasicPokemonRequest() {
        super(GameActionType.PLAY_BASIC_POKEMON);
    }

    public PlayBasicPokemonRequest(String cardId) {
        this();
        this.cardId = cardId;
    }

    public String getCardId() {
        return cardId;
    }

    @Override
    public PlayBasicPokemon toAction() {
        return new PlayBasicPokemon(cardId);
    }
}
