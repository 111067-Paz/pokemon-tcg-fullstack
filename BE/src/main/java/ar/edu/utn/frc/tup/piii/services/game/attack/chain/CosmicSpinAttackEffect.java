package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

@Component
public class CosmicSpinAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Cosmic Spin".equalsIgnoreCase(attackName);
    }

    @Override
    public boolean isPreDamage() {
        return true;
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }
        PlayerState player = context.getAttackerPlayer();
        if (player == null) {
            return;
        }

        boolean hasLunatone = player.getBench().stream()
                .anyMatch(p -> p.getBaseCard() != null && p.getBaseCard().getCardDefinition() != null
                        && "Lunatone".equalsIgnoreCase(p.getBaseCard().getCardDefinition().getName()));

        if (hasLunatone) {
            context.setBaseDamage(context.getBaseDamage() + 30);
            context.getEvents().add(new GameEvent("ATTACK_EFFECT",
                    "Cosmic Spin deals 30 more damage because Lunatone is on the Bench.",
                    player.getUserId()));
        }
    }
}
