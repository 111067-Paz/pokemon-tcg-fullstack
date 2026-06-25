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

/**
 * Strategy to handle Emolga-EX's "Energy Glide" Attack Effect:
 * Search your deck for a Lightning Energy card and attach it to this Pokémon. Shuffle your deck afterward.
 * If you attached Energy in this way, switch this Pokémon with 1 of your Benched Pokémon.
 */
@Component
public class EnergyGlideAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Energy Glide".equalsIgnoreCase(attackName) || "Planeo de Energía".equalsIgnoreCase(attackName);
    }

    @Override
    public boolean isPreDamage() {
        return false;
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PlayerState player = context.getAttackerPlayer();
        PokemonInPlay attacker = context.getActiveAttacker();
        if (player == null || attacker == null || player.getDeck() == null) {
            return;
        }

        CardInstance lightningEnergy = null;
        List<CardInstance> tempDeck = new ArrayList<>(player.getDeck());
        for (CardInstance ci : tempDeck) {
            if (ci.getCardDefinition() != null &&
                    ci.getCardDefinition().getSupertype() == CardSupertype.ENERGY &&
                    ci.getCardDefinition().getEnergyType() == EnergyType.LIGHTNING) {
                lightningEnergy = ci;
                break;
            }
        }

        if (lightningEnergy != null) {
            player.getDeck().remove(lightningEnergy);
            attacker.getAttachedEnergies().add(lightningEnergy);

            // Shuffle deck
            List<CardInstance> deckList = new ArrayList<>(player.getDeck());
            Collections.shuffle(deckList);
            player.setDeck(new ArrayDeque<>(deckList));

            context.getEvents().add(new GameEvent("DECLARE_ATTACK",
                    attacker.getBaseCard().getCardDefinition().getName() + " searched deck, attached Lightning Energy, and shuffled deck.",
                    player.getUserId()));

            // If has benched Pokemon, perform switch
            List<PokemonInPlay> bench = player.getBench();
            if (bench != null && !bench.isEmpty()) {
                PokemonInPlay target = null;
                Long targetId = null;
                if (context.getTargetPokemonIds() != null && !context.getTargetPokemonIds().isEmpty()) {
                    targetId = context.getTargetPokemonIds().get(0);
                } else if (context.getTargetPokemonId() != null) {
                    targetId = context.getTargetPokemonId();
                }

                if (targetId != null) {
                    final Long finalTargetId = targetId;
                    target = bench.stream()
                            .filter(p -> p.getInPlayId() != null &&
                                    ((long) p.getInPlayId().hashCode() == finalTargetId ||
                                     p.getInPlayId().toString().equalsIgnoreCase(String.valueOf(finalTargetId))))
                            .findFirst()
                            .orElse(null);
                }

                if (target == null) {
                    target = bench.get(0);
                }

                attacker.setActive(false);
                target.setActive(true);

                player.getBench().remove(target);
                player.getBench().add(attacker);
                player.setActivePokemon(target);

                context.getEvents().add(new GameEvent("SWITCH_POKEMON",
                        "Switched active " + attacker.getBaseCard().getCardDefinition().getName() + " with " + target.getBaseCard().getCardDefinition().getName(),
                        player.getUserId()));
            }
        } else {
            context.getEvents().add(new GameEvent("DECLARE_ATTACK",
                    "No Lightning Energy found in the deck.",
                    player.getUserId()));
        }
    }
}
