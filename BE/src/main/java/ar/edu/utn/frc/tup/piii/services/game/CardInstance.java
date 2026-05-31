package ar.edu.utn.frc.tup.piii.services.game;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Represents a runtime physical card instance in a match.
 * Extrinsic state: instanceId (unique within the game).
 * Intrinsic state: cardDefinition (shared reference to Flyweight CardDTO).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CardInstance {
    private UUID instanceId;
    private CardDTO cardDefinition;
}
