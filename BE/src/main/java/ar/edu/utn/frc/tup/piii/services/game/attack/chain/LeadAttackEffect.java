package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.TrainerSubtype;
import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Component
@RequiredArgsConstructor
public class LeadAttackEffect implements AttackEffectStrategy {

    private final CoinFlipper coinFlipper;

    @Override
    public boolean supports(String attackName) {
        return "Lead".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PokemonInPlay attacker = context.getActiveAttacker();
        if (attacker == null || attacker.getBaseCard() == null || attacker.getBaseCard().getCardDefinition() == null) {
            return;
        }

        String attackerName = attacker.getBaseCard().getCardDefinition().getName();
        int maxSearch = 1;
        Long playerId = context.getAttackerPlayer().getUserId();

        if ("Skiddo".equalsIgnoreCase(attackerName)) {
            boolean heads = coinFlipper.flipCoin();
            context.getEvents().add(new GameEvent("COIN_FLIP", "Flipped coin for Lead: " + (heads ? "HEADS" : "TAILS"), playerId));
            if (!heads) {
                return;
            }
            maxSearch = 1;
        } else if ("Gogoat".equalsIgnoreCase(attackerName)) {
            maxSearch = 2;
        }

        PlayerState player = context.getAttackerPlayer();
        List<CardInstance> supportersFound = new ArrayList<>();
        List<CardInstance> tempDeck = new ArrayList<>(player.getDeck());
        for (CardInstance cardInstance : tempDeck) {
            CardDTO def = cardInstance.getCardDefinition();
            if (def != null && def.getSupertype() == CardSupertype.TRAINER && def.getTrainerSubtype() == TrainerSubtype.SUPPORTER) {
                supportersFound.add(cardInstance);
                if (supportersFound.size() == maxSearch) {
                    break;
                }
            }
        }

        for (CardInstance found : supportersFound) {
            player.getDeck().remove(found);
            player.getHand().add(found);
        }

        List<CardInstance> remainingDeck = new ArrayList<>(player.getDeck());
        Collections.shuffle(remainingDeck);
        player.setDeck(new ArrayDeque<>(remainingDeck));
    }
}
