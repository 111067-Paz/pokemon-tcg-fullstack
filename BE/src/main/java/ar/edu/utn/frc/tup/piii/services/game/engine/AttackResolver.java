package ar.edu.utn.frc.tup.piii.services.game.engine;

import ar.edu.utn.frc.tup.piii.services.game.attack.chain.AttackChainBuilder;
import ar.edu.utn.frc.tup.piii.services.game.attack.chain.AttackHandler;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackResult;
import ar.edu.utn.frc.tup.piii.services.game.model.GameState;
import ar.edu.utn.frc.tup.piii.services.game.model.GameStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AttackResolver {
    private final AttackChainBuilder chainBuilder;

    public AttackResult executeAttack(GameState gameState, Long attackerId, String attackName, int baseDamage) {
        AttackContext context = new AttackContext(gameState, attackerId, attackName, baseDamage);
        
        AttackHandler rootHandler = chainBuilder.buildChain();
        rootHandler.process(context);
        
        // At the end, check if either player won
        boolean isAttackerWinner = false;
        boolean isDefenderWinner = false;

        // Since the MVP victory checker sets the state to FINISHED, we can inspect that 
        // to simplify the final result. In a full implementation, GameStatus and VictoryEvent
        // handled in the broader GameEngine state reducer logic check this.
        if (gameState.getStatus() == GameStatus.FINISHED) {
            // Just mocked assumption for MVP: game finished during attack.
            isAttackerWinner = true; 
        }

        return new AttackResult(context, isAttackerWinner, isDefenderWinner);
    }
}

