package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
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
public class GatherEnergyAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Gather Energy".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PlayerState player = context.getAttackerPlayer();
        if (player == null || player.getDeck() == null || player.getDeck().isEmpty()) {
            return;
        }

        // Find a basic energy in the deck
        CardInstance basicEnergy = null;
        List<CardInstance> tempDeck = new ArrayList<>(player.getDeck());
        for (CardInstance ci : tempDeck) {
            if (ci.getCardDefinition() != null && 
                    ci.getCardDefinition().getSupertype() == CardSupertype.ENERGY && 
                    Boolean.TRUE.equals(ci.getCardDefinition().getIsBasic())) {
                basicEnergy = ci;
                break;
            }
        }

        if (basicEnergy != null) {
            player.getDeck().remove(basicEnergy);

            // Determine target pokemon
            PokemonInPlay target = null;
            List<PokemonInPlay> allMyPokemon = new ArrayList<>();
            if (player.getActivePokemon() != null) {
                allMyPokemon.add(player.getActivePokemon());
            }
            if (player.getBench() != null) {
                allMyPokemon.addAll(player.getBench());
            }

            Long targetId = context.getTargetPokemonId();
            if (targetId == null && context.getTargetPokemonIds() != null && !context.getTargetPokemonIds().isEmpty()) {
                targetId = context.getTargetPokemonIds().get(0);
            }

            if (targetId != null) {
                final Long tid = targetId;
                target = allMyPokemon.stream()
                        .filter(p -> p.getInPlayId() != null && (long) p.getInPlayId().hashCode() == tid)
                        .findFirst()
                        .orElse(null);
            }

            if (target == null) {
                target = player.getActivePokemon();
            }

            if (target != null) {
                target.getAttachedEnergies().add(basicEnergy);

                // Shuffle deck
                List<CardInstance> deckList = new ArrayList<>(player.getDeck());
                Collections.shuffle(deckList);
                player.setDeck(new ArrayDeque<>(deckList));

                String energyName = basicEnergy.getCardDefinition() != null ? basicEnergy.getCardDefinition().getName() : "Basic Energy";
                context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                        "Gather Energy searched deck, attached " + energyName + " to " + target.getBaseCard().getCardDefinition().getName() + ", and shuffled deck.", 
                        player.getUserId()));
            }
        } else {
            context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                    "Gather Energy failed to find any Basic Energy in the deck.", 
                    player.getUserId()));
        }
    }
}
