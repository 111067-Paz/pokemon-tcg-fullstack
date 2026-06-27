package ar.edu.utn.frc.tup.piii.services.game.attack.chain.passive;

import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;

public interface PostDamagePassiveStrategy {
    boolean supports(String abilityName);
    void execute(AttackContext context, PokemonInPlay owner);
}
