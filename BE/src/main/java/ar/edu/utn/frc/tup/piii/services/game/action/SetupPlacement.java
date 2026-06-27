package ar.edu.utn.frc.tup.piii.services.game.action;

import java.util.List;

/**
 * Setup action where a player chooses which Basic Pokemon goes to the Active slot
 * and which (if any) go to the Bench, before the game transitions to ACTIVE.
 */
public record SetupPlacement(String activeCardId, List<String> benchCardIds) implements GameAction {
}
