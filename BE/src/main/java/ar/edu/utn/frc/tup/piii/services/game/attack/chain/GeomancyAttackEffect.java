package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Component
public class GeomancyAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Geomancy".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PlayerState player = context.getAttackerPlayer();
        if (player == null || player.getBench() == null || player.getBench().isEmpty() || player.getDeck() == null || player.getDeck().isEmpty()) {
            return;
        }

        // Determine which bench Pokemon are targets
        List<PokemonInPlay> targets = new ArrayList<>();
        List<Long> targetIds = context.getTargetPokemonIds();
        
        if (targetIds != null && !targetIds.isEmpty()) {
            for (Long tid : targetIds) {
                player.getBench().stream()
                        .filter(p -> p.getInPlayId() != null && (long) p.getInPlayId().hashCode() == tid)
                        .findFirst()
                        .ifPresent(targets::add);
            }
        }

        // Fallback: if no target matched, select up to 2 bench Pokemon
        if (targets.isEmpty()) {
            int benchSize = player.getBench().size();
            targets.add(player.getBench().get(0));
            if (benchSize > 1) {
                targets.add(player.getBench().get(1));
            }
        }

        // We can attach to at most 2 bench Pokemon (and at most the size of target list)
        int maxAttaches = Math.min(2, targets.size());
        int attachedCount = 0;

        for (int i = 0; i < maxAttaches; i++) {
            PokemonInPlay target = targets.get(i);
            // Search for Fairy Energy
            CardInstance fairyEnergy = null;
            List<CardInstance> tempDeck = new ArrayList<>(player.getDeck());
            for (CardInstance ci : tempDeck) {
                if (ci.getCardDefinition() != null && 
                        ci.getCardDefinition().getSupertype() == CardSupertype.ENERGY && 
                        ci.getCardDefinition().getEnergyType() == EnergyType.FAIRY) {
                    fairyEnergy = ci;
                    break;
                }
            }

            if (fairyEnergy != null) {
                player.getDeck().remove(fairyEnergy);
                target.getAttachedEnergies().add(fairyEnergy);
                attachedCount++;
                
                context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                        "Geomancy attached Fairy Energy from deck to " + target.getBaseCard().getCardDefinition().getName(), 
                        player.getUserId()));
            } else {
                break; // No more Fairy Energy in deck
            }
        }

        if (attachedCount > 0) {
            // Shuffle deck
            List<CardInstance> deckList = new ArrayList<>(player.getDeck());
            Collections.shuffle(deckList);
            player.setDeck(new ArrayDeque<>(deckList));
        } else {
            context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                    "Geomancy failed to find any Fairy Energy in the deck.", 
                    player.getUserId()));
        }
    }
}
