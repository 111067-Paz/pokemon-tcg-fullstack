package ar.edu.utn.frc.tup.piii.services.game.turn;

import ar.edu.utn.frc.tup.piii.services.game.model.GameState;

public interface TurnPhaseState {

    /**
     * Lógica que se ejecuta al entrar en la fase (ej. robar carta).
     */
    void onEnter(GameState state);

    /**
     * Determina el siguiente estado en el ciclo del turno.
     * @return El siguiente estado concreto.
     */
    TurnPhaseState nextPhase();

    /**
     * Devuelve el nombre identificador de la fase.
     */
    String getPhaseName();
}

