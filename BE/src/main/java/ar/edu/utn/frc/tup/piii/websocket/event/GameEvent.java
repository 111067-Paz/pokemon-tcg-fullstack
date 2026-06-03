package ar.edu.utn.frc.tup.piii.websocket.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Representa un evento del juego ocurrido en el motor de reglas.
 * Se utiliza para registrar la auditoría inmutable y notificar a los clientes vía WebSocket.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GameEvent {
    private String type;
    private String message;
    private Long playerId;
}
