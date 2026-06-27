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
public class FlameChargeAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Flame Charge".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PlayerState player = context.getAttackerPlayer();
        PokemonInPlay attacker = context.getActiveAttacker();
        if (player != null && attacker != null && player.getDeck() != null) {
            CardInstance fireEnergy = null;
            List<CardInstance> tempDeck = new ArrayList<>(player.getDeck());
            for (CardInstance ci : tempDeck) {
                if (ci.getCardDefinition() != null && 
                        ci.getCardDefinition().getSupertype() == CardSupertype.ENERGY && 
                        ci.getCardDefinition().getEnergyType() == EnergyType.FIRE) {
                    fireEnergy = ci;
                    break;
                }
            }

            if (fireEnergy != null) {
                player.getDeck().remove(fireEnergy);
                attacker.getAttachedEnergies().add(fireEnergy);
                
                // Shuffle deck
                List<CardInstance> deckList = new ArrayList<>(player.getDeck());
                Collections.shuffle(deckList);
                player.setDeck(new ArrayDeque<>(deckList));

                context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                        attacker.getBaseCard().getCardDefinition().getName() + " searched deck, attached Fire Energy, and shuffled deck.", 
                        player.getUserId()));
            } else {
                context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                        "No Fire Energy found in the deck.", 
                        player.getUserId()));
            }
        }
    }
}
