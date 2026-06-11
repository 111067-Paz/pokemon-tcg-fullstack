package ar.edu.utn.frc.tup.piii.services.game.engine;

import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Resultado del procesamiento de una acción de juego por parte del motor funcional.
 * Contiene el estado del juego actualizado y la lista de eventos generados.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GameResult {
    private GameState updatedState;
    private List<GameEvent> events;
}
