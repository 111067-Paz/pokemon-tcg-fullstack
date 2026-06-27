package ar.edu.utn.frc.tup.piii.services.game.damage;

import ar.edu.utn.frc.tup.piii.services.game.attack.chain.ModifierHandler;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import org.springframework.stereotype.Component;

@Component
public class DamageCalculator {

    private final ModifierHandler modifierHandler;
    private final boolean isFallback;

    @org.springframework.beans.factory.annotation.Autowired
    public DamageCalculator(ModifierHandler modifierHandler) {
        this.modifierHandler = modifierHandler;
        this.isFallback = false;
    }

    public DamageCalculator() {
        this.isFallback = true;
        this.modifierHandler = new ModifierHandler(null) {
            @Override
            public void applyAttackerModifiers(AttackContext context) {
                PokemonInPlay attacker = context.getActiveAttacker();
                if (attacker != null) {
                    if (attacker.getAttachedTool() != null && "Muscle Band".equalsIgnoreCase(attacker.getAttachedTool().getCardDefinition().getName())) {
                        context.setBaseDamage(context.getBaseDamage() + 20);
                    }
                    if (attacker.isMoonblastEffectActive()) {
                        context.setBaseDamage(context.getBaseDamage() - 20);
                    }
                }
            }

            @Override
            public int applyDefenderModifiers(AttackContext context, int damage) {
                PokemonInPlay defender = context.getActiveDefender();
                if (defender == null) {
                    return damage;
                }
                if (defender.getAttachedTool() != null && "Hard Charm".equalsIgnoreCase(defender.getAttachedTool().getCardDefinition().getName())) {
                    damage -= 20;
                }
                if (defender.getBaseCard() != null && defender.getBaseCard().getCardDefinition() != null) {
                    java.util.List<ar.edu.utn.frc.tup.piii.dtos.card.AbilityDTO> abilities = defender.getBaseCard().getCardDefinition().getAbilities();
                    if (abilities != null) {
                        boolean hasFurCoat = abilities.stream()
                                .anyMatch(a -> "Fur Coat".equalsIgnoreCase(a.getName()));
                        if (hasFurCoat) {
                            damage -= 20;
                        }
                    }
                }
                if (defender.isImmuneToAttacks()) {
                    damage = 0;
                }
                if (defender.isHardenActive() && damage <= 60) {
                    damage = 0;
                }
                return damage;
            }
        };
    }

    public void calculate(AttackContext ctx) {
        int damage = ctx.getBaseDamage();
        
        PokemonInPlay attacker = ctx.getActiveAttacker();
        PokemonInPlay defender = ctx.getActiveDefender();
        ar.edu.utn.frc.tup.piii.services.game.GameState state = ctx.getGameState();

        // 1. Base damage (above)
        
        // 2. Attacker modifiers
        if (isFallback) {
            modifierHandler.applyAttackerModifiers(ctx);
            damage = ctx.getBaseDamage();
        }
        
        // 3. Weakness x2, Resistance, and Defender modifiers (bypassed by Mist Slash)
        if (!"Mist Slash".equalsIgnoreCase(ctx.getAttackName())) {
            boolean hasNoWeakness = false;
            if (state != null && state.getStadiumCard() != null && "Shadow Circle".equalsIgnoreCase(state.getStadiumCard().getCardDefinition().getName())) {
                hasNoWeakness = defender.getAttachedEnergies().stream()
                        .anyMatch(ci -> ci.getCardDefinition().getEnergyType() == ar.edu.utn.frc.tup.piii.enums.EnergyType.DARKNESS);
            }
            
            if (!"Rock Wrecker".equalsIgnoreCase(ctx.getAttackName())) {
                if (!hasNoWeakness && defender.getWeakness() != null && defender.getWeakness().equalsIgnoreCase(attacker.getType())) {
                    Integer weaknessMult = defender.getWeaknessMult();
                    damage *= (weaknessMult != null ? weaknessMult : 2);
                }

                // 4. Resistance: subtract the card's own resistanceValue (stored negative; fallback -20 for xy1)
                if (!"Puncture".equalsIgnoreCase(ctx.getAttackName()) && !"Buster Swing".equalsIgnoreCase(ctx.getAttackName()) && defender.getResistance() != null && defender.getResistance().equalsIgnoreCase(attacker.getType())) {
                    Integer resistanceValue = defender.getResistanceValue();
                    damage += (resistanceValue != null ? resistanceValue : -20);
                }
            }

            // 5. Defender modifiers
            damage = modifierHandler.applyDefenderModifiers(ctx, damage);
        }

        // 6. Minimum 0
        damage = Math.max(0, damage);

        ctx.setCalculatedDamage(damage);

        // Convert to damage counters and apply (1 counter = 10 damage)
        int counters = (int) Math.ceil((double) damage / 10);
        defender.takeDamage(counters);
    }
}

