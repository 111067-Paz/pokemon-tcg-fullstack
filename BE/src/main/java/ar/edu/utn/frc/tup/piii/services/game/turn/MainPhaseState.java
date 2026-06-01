package ar.edu.utn.frc.tup.piii.services.game.turn;

import ar.edu.utn.frc.tup.piii.services.game.model.GameState;

public class MainPhaseState implements TurnPhaseState {

    @Override
    public void onEnter(GameState state) {
        // Acá el jugador puede hacer múltiples acciones (bajar cartas, energías, retirarse).
        // No hay lógica automática al "entrar" a esta fase, espera comandos del usuario.
    }

    @Override
    public TurnPhaseState nextPhase() {
        return new AttackPhaseState();
    }

    @Override
    public String getPhaseName() {
        return "MAIN_PHASE";
    }
}

