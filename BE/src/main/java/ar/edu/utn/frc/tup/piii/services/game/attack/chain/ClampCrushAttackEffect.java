package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ClampCrushAttackEffect implements AttackEffectStrategy {

    private final CoinFlipper coinFlipper;

    @Override
    public boolean supports(String attackName) {
        return "Clamp Crush".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        boolean coinHeads = coinFlipper.flipCoin();
        context.getEvents().add(new GameEvent("COIN_FLIP", "Clamp Crush coin flip: " + (coinHeads ? "HEADS" : "TAILS"), context.getAttackerPlayer().getUserId()));

        if (coinHeads) {
            PokemonInPlay defender = context.getActiveDefender();
            if (defender != null && defender.getAttachedEnergies() != null && !defender.getAttachedEnergies().isEmpty()) {
                CardInstance discarded = defender.getAttachedEnergies().remove(0);
                context.getDefenderPlayer().getDiscardPile().add(discarded);
                
                String cardName = discarded.getCardDefinition() != null ? discarded.getCardDefinition().getName() : "Energy";
                context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                        "Clamp Crush discarded one energy from defender: " + cardName, 
                        context.getAttackerPlayer().getUserId()));
            }
        }
    }
}
