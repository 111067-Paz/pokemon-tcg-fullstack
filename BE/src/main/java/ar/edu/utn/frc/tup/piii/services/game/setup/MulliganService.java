package ar.edu.utn.frc.tup.piii.services.game.setup;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Service responsible for handling the Mulligan rule (RF-01a).
 * If a player's initial hand contains no Basic Pokemon, they must reveal their hand,
 * shuffle it back into their deck, and draw 7 new cards.
 * The opponent accrues an extra card per mulligan, drawn only once both players
 * have placed their Active Pokemon (granted in GameSetupService.finalizeSetup).
 */
@Service
public class MulliganService {

    /**
     * Checks if a player MUST take a mulligan (no Basic Pokemon in hand).
     */
    public boolean needsMulligan(PlayerState player) {
        return !hasBasicPokemon(player.getHand());
    }

    /**
     * Applies a single mulligan step for a player.
     * @param player The player performing the mulligan.
     * @param opponent The opponent who accrues an extra card, granted later at setup finalization.
     */
    public void applyMulligan(PlayerState player, PlayerState opponent) {
        int playerMulliganCountBefore = player.getMulliganCount();
        player.setMulliganCount(playerMulliganCountBefore + 1);
        
        // 1. Return hand to deck
        List<CardInstance> currentDeck = new ArrayList<>(player.getDeck());
        currentDeck.addAll(player.getHand());
        player.getHand().clear();

        // 2. Shuffle
        Collections.shuffle(currentDeck);

        // 3. Rebuild Deque and Draw 7
        player.getDeck().clear();
        currentDeck.forEach(card -> player.getDeck().addLast(card));

        for (int i = 0; i < 7 && !player.getDeck().isEmpty(); i++) {
            player.getHand().add(player.getDeck().pollFirst());
        }

        // 4. Opponent accrues 1 extra card per mulligan only if they do not need a mulligan
        // and did not perform a mulligan in this or a later round.
        if (!needsMulligan(opponent) && opponent.getMulliganCount() <= playerMulliganCountBefore) {
            opponent.setPendingMulliganBonusDraws(opponent.getPendingMulliganBonusDraws() + 1);
        }
    }

    /**
     * Draws the cards accrued via {@link #applyMulligan} for a player and resets the counter.
     * Must be called once both players have placed their Active Pokemon, before prizes are dealt.
     */
    public void grantPendingBonusDraws(PlayerState player) {
        int pending = player.getPendingMulliganBonusDraws();
        for (int i = 0; i < pending && !player.getDeck().isEmpty(); i++) {
            player.getHand().add(player.getDeck().pollFirst());
        }
        player.setPendingMulliganBonusDraws(0);
    }

    /**
     * Checks if the hand contains at least one Basic Pokemon.
     * Rules: Supertype must be "Pokemon" and subtypes must contain "Basic".
     */
    private boolean hasBasicPokemon(List<CardInstance> hand) {
        if (hand == null || hand.isEmpty()) {
            return false;
        }
        return hand.stream().anyMatch(card -> 
            card.getCardDefinition() != null &&
            CardSupertype.POKEMON == card.getCardDefinition().getSupertype() && 
            card.getCardDefinition().getSubtypes() != null && 
            card.getCardDefinition().getSubtypes().stream().anyMatch(s -> "Basic".equalsIgnoreCase(s))
        );
    }
}
