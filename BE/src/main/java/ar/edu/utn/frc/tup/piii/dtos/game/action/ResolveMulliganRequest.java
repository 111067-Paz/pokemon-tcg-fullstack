package ar.edu.utn.frc.tup.piii.dtos.game.action;

import ar.edu.utn.frc.tup.piii.enums.GameActionType;
import ar.edu.utn.frc.tup.piii.services.game.action.GameAction;
import ar.edu.utn.frc.tup.piii.services.game.action.ResolveMulligan;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
public final class ResolveMulliganRequest extends GameActionRequest {

    private boolean needsMulligan;

    @JsonCreator
    public ResolveMulliganRequest(@JsonProperty("needsMulligan") boolean needsMulligan) {
        super(GameActionType.MULLIGAN_DECISION);
        this.needsMulligan = needsMulligan;
    }

    @Override
    public GameAction toAction() {
        return new ResolveMulligan(needsMulligan);
    }
}
