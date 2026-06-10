package ar.edu.utn.frc.tup.piii.dtos.game.action;

import ar.edu.utn.frc.tup.piii.services.game.action.EvolvePokemon;
import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import java.util.UUID;

public final class EvolvePokemonRequest extends GameActionRequest {

    private UUID cardId;
    private Long targetPokemonId;

    public EvolvePokemonRequest() {
        super(GameActionType.EVOLVE_POKEMON);
    }

    public EvolvePokemonRequest(UUID cardId, Long targetPokemonId) {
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
    public EvolvePokemon toAction() {
        return new EvolvePokemon(cardId != null ? cardId.toString() : null, targetPokemonId);
    }
}
