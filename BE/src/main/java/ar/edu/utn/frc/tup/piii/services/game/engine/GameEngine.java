package ar.edu.utn.frc.tup.piii.services.game.engine;

import ar.edu.utn.frc.tup.piii.dtos.game.action.GameAction;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Motor funcional de reglas de juego (Functional Core).
 * 
 * <p>En esta etapa de desarrollo (PTM 4), actúa como un Stub provisional
 * que no bloquea la integración de la base de datos ni de WebSockets.</p>
 */
@Component
public class GameEngine {

    public GameResult processAction(GameState currentState, Long playerId, GameAction action) {
        // TODO: En PTM 2 + PTM 3 se integrará RuleValidator (State Pattern) y CardEffectStrategy (Strategy Pattern)
        
        List<GameEvent> events = new ArrayList<>();
        events.add(new GameEvent(
            "ACTION_PROCESSED", 
            "Action of type " + action.getClass().getSimpleName() + " processed by GameEngine (Stub)", 
            playerId
        ));
        
        return new GameResult(currentState, events);
    }
}
