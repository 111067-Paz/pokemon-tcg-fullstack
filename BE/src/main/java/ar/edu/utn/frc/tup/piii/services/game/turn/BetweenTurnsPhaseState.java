package ar.edu.utn.frc.tup.piii.services.game.turn;

import ar.edu.utn.frc.tup.piii.services.game.GameState;

public class BetweenTurnsPhaseState implements TurnPhaseState {

    @Override
    public void onEnter(GameState state) {
        // MUY IMPORTANTE: Como esta clase es un POJO instanciado con "new", 
        // no tiene el StatusEffectManager inyectado por Spring.
        // La ejecución pesada (procesar veneno/quemadura) sucederá
        // cuando el TurnEngine de tus compañeros orqueste la transición.
        // 
        // En este state, nos limitaremos a cambiar el turno en el GameState 
        // para prepararnos para la siguiente DrawPhase.
        
        Long activePlayerId = state.getActivePlayerId();
        if (activePlayerId != null) {
            Long opponentId = state.getPlayer1State().getUserId().equals(activePlayerId) ? state.getPlayer2State().getUserId() : state.getPlayer1State().getUserId();
            state.setActivePlayerId(opponentId);
            
            // Incrementamos el turno global del juego
            state.setTurnNumber(state.getTurnNumber() + 1);
        }
    }

    @Override
    public TurnPhaseState nextPhase() {
        // Volvemos a empezar el ciclo para el otro jugador.
        return new DrawPhaseState();
    }

    @Override
    public String getPhaseName() {
        return "BETWEEN_TURNS_PHASE";
    }
}
