package ar.edu.utn.frc.tup.piii.dtos.game.action.request;

import ar.edu.utn.frc.tup.piii.dtos.game.action.AttachTool;
import ar.edu.utn.frc.tup.piii.enums.GameActionType;

public final class AttachToolRequest extends GameActionRequest {

    private String cardId;
    private Long targetPokemonId;

    public AttachToolRequest() {
        super(GameActionType.ATTACH_TOOL);
    }

    public AttachToolRequest(String cardId, Long targetPokemonId) {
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
    public AttachTool toAction() {
        return new AttachTool(cardId, targetPokemonId);
    }
}
