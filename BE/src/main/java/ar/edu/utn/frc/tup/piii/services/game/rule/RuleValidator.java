package ar.edu.utn.frc.tup.piii.services.game.rule;

import ar.edu.utn.frc.tup.piii.services.game.model.GameState;
import ar.edu.utn.frc.tup.piii.services.game.turn.TurnPhaseState;
import org.springframework.stereotype.Component;

@Component
public class RuleValidator {

    /**
     * Verifica si una acción específica se puede realizar en la fase actual del juego.
     *
     * @param state El estado actual del juego.
     * @param currentPhase La fase de turno actual en la que está el jugador.
     * @param actionType El tipo de acción que intenta realizar (ej: "ATTACK", "PLAY_ENERGY").
     * @return true si la regla permite la acción.
     */
    public boolean isActionAllowed(GameState state, TurnPhaseState currentPhase, String actionType) {
        // En una arquitectura limpia real, esto debería delegar a la fase o apoyarse en el patrón Strategy.
        // Pero como base: Si no estás en la MAIN_PHASE, no podés bajar cartas ni energías.

        if ("ATTACK".equalsIgnoreCase(actionType)) {
            return "MAIN_PHASE".equals(currentPhase.getPhaseName());
        }

        if ("PLAY_ENERGY".equalsIgnoreCase(actionType) || "PLAY_POKEMON".equalsIgnoreCase(actionType)) {
            return "MAIN_PHASE".equals(currentPhase.getPhaseName());
        }

        // Por defecto, si no hay regla explícita que lo habilite, no se puede.
        return false;
    }
}

