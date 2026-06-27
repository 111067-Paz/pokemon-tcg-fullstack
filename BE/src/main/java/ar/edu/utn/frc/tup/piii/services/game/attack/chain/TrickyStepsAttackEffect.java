package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class TrickyStepsAttackEffect implements AttackEffectStrategy {

    @Override
    public boolean supports(String attackName) {
        return "Tricky Steps".equalsIgnoreCase(attackName);
    }

    @Override
    public void execute(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        PokemonInPlay defender = context.getActiveDefender();
        List<PokemonInPlay> bench = context.getDefenderPlayer().getBench();

        if (defender != null && defender.getAttachedEnergies() != null && !defender.getAttachedEnergies().isEmpty() 
                && bench != null && !bench.isEmpty()) {

            List<Long> targetIds = context.getTargetPokemonIds();
            PokemonInPlay target = null;

            if (targetIds != null && !targetIds.isEmpty()) {
                Long tid = targetIds.get(0);
                target = bench.stream()
                        .filter(p -> p.getInPlayId() != null && (long) p.getInPlayId().hashCode() == tid)
                        .findFirst()
                        .orElse(null);
            }

            if (target == null && context.getTargetPokemonId() != null) {
                Long tid = context.getTargetPokemonId();
                target = bench.stream()
                        .filter(p -> p.getInPlayId() != null && (long) p.getInPlayId().hashCode() == tid)
                        .findFirst()
                        .orElse(null);
            }

            if (target == null) {
                target = bench.get(0);
            }

            CardInstance energyToMove = defender.getAttachedEnergies().remove(0);
            target.getAttachedEnergies().add(energyToMove);

            String energyName = energyToMove.getCardDefinition() != null ? energyToMove.getCardDefinition().getName() : "Energy";
            context.getEvents().add(new GameEvent("DECLARE_ATTACK", 
                    "Tricky Steps moved " + energyName + " from opponent's Active " + defender.getBaseCard().getCardDefinition().getName() + " to " + target.getBaseCard().getCardDefinition().getName(), 
                    context.getAttackerPlayer().getUserId()));
        }
    }
}
