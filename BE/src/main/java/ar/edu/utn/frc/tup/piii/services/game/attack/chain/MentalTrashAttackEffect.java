package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Strategy to handle Malamar's "Mental Trash" Attack Effect:
 * Your opponent flips 4 coins. For each tails, he or she discards a card from his or her hand.
 */
@Component
@RequiredArgsConstructor
public class MentalTrashAttackEffect implements AttackEffectStrategy {

    private final CoinFlipper coinFlipper;
    private final Random random = new Random();

    @Override
    public boolean supports(String attackName) {
        return "Mental Trash".equalsIgnoreCase(attackName);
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
        PlayerState opponent = context.getDefenderPlayer();
        if (opponent == null || opponent.getHand().isEmpty()) {
            return;
        }

        int tailsCount = 0;
        for (int i = 0; i < 4; i++) {
            if (!coinFlipper.flipCoin()) {
                tailsCount++;
            }
        }

        Long playerId = context.getAttackerPlayer().getUserId();
        context.getEvents().add(new GameEvent("COIN_FLIP", "Flipped 4 coins for Mental Trash, tails count: " + tailsCount, playerId));

        if (tailsCount > 0) {
            int toDiscard = Math.min(tailsCount, opponent.getHand().size());
            List<CardInstance> discarded = new ArrayList<>();
            for (int i = 0; i < toDiscard; i++) {
                int index = random.nextInt(opponent.getHand().size());
                CardInstance card = opponent.getHand().remove(index);
                discarded.add(card);
                opponent.getDiscardPile().add(card);
            }
            context.getEvents().add(new GameEvent("CARD_DISCARDED",
                    "Mental Trash: opponent discarded " + discarded.size() + " cards from hand.",
                    playerId));
        }
    }
}
