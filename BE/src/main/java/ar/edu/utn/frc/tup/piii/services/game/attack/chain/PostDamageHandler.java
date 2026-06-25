package ar.edu.utn.frc.tup.piii.services.game.attack.chain;

import ar.edu.utn.frc.tup.piii.dtos.card.AbilityDTO;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.attack.chain.passive.PostDamagePassiveStrategy;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.status.StatusEffectManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import lombok.RequiredArgsConstructor;

import java.util.List;

@Component
public class PostDamageHandler extends AttackHandler {

    private final StatusEffectManager statusEffectManager;
    private final List<PostDamagePassiveStrategy> passiveStrategies;
    private final List<AttackEffectStrategy> strategies;

    public PostDamageHandler(StatusEffectManager statusEffectManager, List<PostDamagePassiveStrategy> passiveStrategies) {
        this.statusEffectManager = statusEffectManager;
        this.passiveStrategies = passiveStrategies;
        this.strategies = new java.util.ArrayList<>();
    }

    @Autowired
    public PostDamageHandler(StatusEffectManager statusEffectManager, List<PostDamagePassiveStrategy> passiveStrategies, List<AttackEffectStrategy> strategies) {
        this.statusEffectManager = statusEffectManager;
        this.passiveStrategies = passiveStrategies;
        this.strategies = strategies;
    }

    @Override
    public void process(AttackContext context) {
        statusEffectManager.applyAttackEffect(context);

        if (strategies != null) {
            for (AttackEffectStrategy strategy : strategies) {
                if (strategy.supports(context.getAttackName()) && !strategy.isPreDamage()) {
                    strategy.execute(context);
                }
            }
        }

        applyPassiveAbilities(context);

        handleNext(context);
    }

    private void applyPassiveAbilities(AttackContext context) {
        PokemonInPlay defender = context.getActiveDefender();
        invokePassiveStrategies(context, defender);
    }

    private void invokePassiveStrategies(AttackContext context, PokemonInPlay pokemon) {
        if (pokemon != null && pokemon.getBaseCard() != null && pokemon.getBaseCard().getCardDefinition() != null) {
            List<AbilityDTO> abilities = pokemon.getBaseCard().getCardDefinition().getAbilities();
            if (abilities != null) {
                for (AbilityDTO ability : abilities) {
                    for (PostDamagePassiveStrategy strategy : passiveStrategies) {
                        if (strategy.supports(ability.getName())) {
                            strategy.execute(context, pokemon);
                        }
                    }
                }
            }
        }
    }
}

