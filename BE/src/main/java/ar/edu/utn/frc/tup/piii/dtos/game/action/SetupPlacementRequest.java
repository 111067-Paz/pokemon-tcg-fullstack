package ar.edu.utn.frc.tup.piii.dtos.game.action;

import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import ar.edu.utn.frc.tup.piii.services.game.action.GameAction;
import ar.edu.utn.frc.tup.piii.services.game.action.SetupPlacement;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
public final class SetupPlacementRequest extends GameActionRequest {

    private String activeCardId;
    private List<String> benchCardIds;

    @JsonCreator
    public SetupPlacementRequest(@JsonProperty("activeCardId") String activeCardId,
                                 @JsonProperty("benchCardIds") List<String> benchCardIds) {
        super(GameActionType.SETUP_PLACEMENT);
        this.activeCardId = activeCardId;
        this.benchCardIds = benchCardIds != null ? benchCardIds : new ArrayList<>();
    }

    @Override
    public GameAction toAction() {
        return new SetupPlacement(activeCardId, benchCardIds);
    }
}
