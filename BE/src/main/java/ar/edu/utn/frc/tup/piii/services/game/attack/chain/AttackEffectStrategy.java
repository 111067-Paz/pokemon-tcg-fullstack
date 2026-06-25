package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;

public interface AttackEffectStrategy {
    boolean supports(String attackName);
    void execute(AttackContext context);
    default boolean isPreDamage() {
        return false;
    }
}
