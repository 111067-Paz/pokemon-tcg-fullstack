package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.services.game.model.VictoryResult;
import ar.edu.utn.frc.tup.piii.services.game.victory.VictoryConditionChecker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class VictoryCheckHandler extends AttackHandler {
    private final VictoryConditionChecker victoryConditionChecker;

    @Override
    public void process(AttackContext context) {
        Optional<VictoryResult> victoryResult = victoryConditionChecker.check(context.getGameState());

        if (victoryResult.isPresent()) {
            VictoryResult victory = victoryResult.get();
            context.getGameState().setStatus(GameStatus.FINISHED);
            context.getGameState().setWinnerId(victory.getWinnerId());
            context.getGameState().setVictoryType(victory.getVictoryType());
            context.setTurnEnded(true); // Game ends, turn ends naturally
            return;
        }

        handleNext(context);
    }
}

