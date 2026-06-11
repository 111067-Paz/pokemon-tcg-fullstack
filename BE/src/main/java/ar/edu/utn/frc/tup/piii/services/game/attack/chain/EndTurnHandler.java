package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.turn.TurnManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EndTurnHandler extends AttackHandler {

    private final TurnManager turnManager;

    @Override
    public void process(AttackContext context) {
        // Automatically end turn after attacking, per rules contract
        context.setTurnEnded(true);
        if (turnManager != null && context.getGameState() != null) {
            turnManager.endTurn(context.getGameState());
        }
        handleNext(context);
    }
}
