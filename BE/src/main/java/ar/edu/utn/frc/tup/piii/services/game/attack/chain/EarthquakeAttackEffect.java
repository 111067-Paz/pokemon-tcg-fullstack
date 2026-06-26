package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

@Component
public class EarthquakeAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Earthquake".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }
        PlayerState attackerPlayer = context.getAttackerPlayer();
        if (attackerPlayer == null) {
            return;
        }
        for (PokemonInPlay benchPk : attackerPlayer.getBench()) {
            benchPk.takeDamage(1); // 10 damage = 1 counter
            context.getEvents().add(new GameEvent("DAMAGE",
                    benchPk.getBaseCard().getCardDefinition().getName() + " took 10 damage from Earthquake.",
                    attackerPlayer.getUserId()));
        }
    }
}
