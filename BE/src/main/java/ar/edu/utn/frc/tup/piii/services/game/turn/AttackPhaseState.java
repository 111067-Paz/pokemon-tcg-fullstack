package ar.edu.utn.frc.tup.piii.services.game.turn;

import ar.edu.utn.frc.tup.piii.services.game.model.GameState;

public class AttackPhaseState implements TurnPhaseState {

    @Override
    public void onEnter(GameState state) {
        // En esta fase es donde el motor toma el control para resolver el combate.
        // Si hay ataque, el engine lo procesa.
    }

    @Override
    public TurnPhaseState nextPhase() {
        // Una vez que termina el ataque (o se skipea), pasamos al paso entre turnos.
        return new BetweenTurnsPhaseState();
    }

    @Override
    public String getPhaseName() {
        return "ATTACK_PHASE";
    }
}

