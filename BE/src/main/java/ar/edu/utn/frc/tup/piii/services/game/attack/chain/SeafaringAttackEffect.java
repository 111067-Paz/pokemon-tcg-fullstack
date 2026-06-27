package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class SeafaringAttackEffect implements AttackEffectStrategy {

    private final CoinFlipper coinFlipper;

    @Override
    public boolean supports(String attackName) {
        return "Seafaring".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PlayerState player = context.getAttackerPlayer();
        if (player.getBench() == null || player.getBench().isEmpty()) {
            return;
        }

        int headsCount = 0;
        List<String> outcomes = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            boolean heads = coinFlipper.flipCoin();
            if (heads) {
                headsCount++;
                outcomes.add("HEADS");
            } else {
                outcomes.add("TAILS");
            }
        }

        Long playerId = player.getUserId();
        context.getEvents().add(new GameEvent("COIN_FLIP", "Flipped 3 coins for Seafaring: " + String.join(", ", outcomes), playerId));

        if (headsCount == 0) {
            return;
        }

        List<Long> targetIds = context.getTargetPokemonIds();

        int attachedCount = 0;
        for (int h = 0; h < headsCount; h++) {
            CardInstance waterEnergy = player.getDiscardPile().stream()
                    .filter(c -> c.getCardDefinition() != null 
                            && c.getCardDefinition().getSupertype() == CardSupertype.ENERGY 
                            && c.getCardDefinition().getEnergyType() == EnergyType.WATER)
                    .findFirst()
                    .orElse(null);

            if (waterEnergy != null) {
                player.getDiscardPile().remove(waterEnergy);

                PokemonInPlay target = null;
                if (targetIds != null && !targetIds.isEmpty()) {
                    int targetIndex = Math.min(h, targetIds.size() - 1);
                    Long tid = targetIds.get(targetIndex);
                    target = player.getBench().stream()
                            .filter(p -> p.getInPlayId() != null && (long) p.getInPlayId().hashCode() == tid)
                            .findFirst()
                            .orElse(null);
                }
                if (target == null) {
                    target = player.getBench().get(0);
                }

                target.getAttachedEnergies().add(waterEnergy);
                attachedCount++;
                context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                        "Attached Water Energy from discard to " + target.getBaseCard().getCardDefinition().getName(), 
                        playerId));
            } else {
                break; // No more Water Energy in discard pile
            }
        }
    }
}
