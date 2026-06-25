package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class QuickAttackDamageModifier implements AttackEffectStrategy {

    private final CoinFlipper coinFlipper;

    @Override
    public boolean supports(String attackName) {
        return "Quick Attack".equalsIgnoreCase(attackName) || "Water Splash".equalsIgnoreCase(attackName);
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

        boolean heads = coinFlipper.flipCoin();
        Long playerId = context.getAttackerPlayer().getUserId();
        context.getEvents().add(new GameEvent("COIN_FLIP", "Flipped coin for Quick Attack: " + (heads ? "HEADS" : "TAILS"), playerId));

        if (heads) {
            int extraDamage = 20;
            String text = context.getEffectText();
            if (text != null) {
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("does (\\d+) more damage", java.util.regex.Pattern.CASE_INSENSITIVE).matcher(text);
                if (m.find()) {
                    extraDamage = Integer.parseInt(m.group(1));
                }
            }
            context.setBaseDamage(context.getBaseDamage() + extraDamage);
        }
    }
}
