package ar.edu.utn.frc.tup.piii.dtos.game.action;

import ar.edu.utn.frc.tup.piii.services.game.action.AttachTool;
import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import java.util.UUID;

public final class AttachToolRequest extends GameActionRequest {

    private UUID cardId;
    private Long targetPokemonId;

    public AttachToolRequest() {
        super(GameActionType.ATTACH_TOOL);
    }

    public AttachToolRequest(UUID cardId, Long targetPokemonId) {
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
    public AttachTool toAction() {
        return new AttachTool(cardId != null ? cardId.toString() : null, targetPokemonId);
    }
}
