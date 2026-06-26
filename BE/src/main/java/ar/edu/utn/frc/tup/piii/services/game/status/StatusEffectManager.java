package ar.edu.utn.frc.tup.piii.services.game.status;

import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.engine.util.CoinFlipper;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.enums.SpecialCondition;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class StatusEffectManager {
    private final CoinFlipper coinFlipper;

    public void applyCondition(PokemonInPlay pokemon, SpecialCondition condition) {
        applyCondition(null, pokemon, condition);
    }

    public void applyCondition(PlayerState player, PokemonInPlay pokemon, SpecialCondition condition) {
        if (hasSweetVeilActive(player, pokemon)) {
            return;
        }
        if (condition == SpecialCondition.ASLEEP || condition == SpecialCondition.CONFUSED || condition == SpecialCondition.PARALYZED) {
            pokemon.getConditions().remove(SpecialCondition.ASLEEP);
            pokemon.getConditions().remove(SpecialCondition.CONFUSED);
            pokemon.getConditions().remove(SpecialCondition.PARALYZED);
        }
        pokemon.getConditions().add(condition);
    }

    public void clearAllConditions(PokemonInPlay pokemon) {
        pokemon.getConditions().clear();
    }

    public void processBetweenTurns(PokemonInPlay pokemon) {
        if (pokemon == null || pokemon.getConditions().isEmpty()) {
            return;
        }

        // 1. POISONED
        if (pokemon.getConditions().contains(SpecialCondition.POISONED)) {
            pokemon.takeDamage(1);
        }

        // 2. BURNED
        if (pokemon.getConditions().contains(SpecialCondition.BURNED)) {
            if (!coinFlipper.flipCoin()) {
                pokemon.takeDamage(2);
            }
        }

        // 3. ASLEEP
        if (pokemon.getConditions().contains(SpecialCondition.ASLEEP)) {
            if (coinFlipper.flipCoin()) {
                pokemon.getConditions().remove(SpecialCondition.ASLEEP);
            }
        }

        // 4. PARALYZED
        // Paralyzed is cleared at the end of the player's turn. 
        // Assuming between-turns is called for the active player passing the turn.
        if (pokemon.getConditions().contains(SpecialCondition.PARALYZED)) {
            pokemon.getConditions().remove(SpecialCondition.PARALYZED);
        }
    }

    private static final String COIN_FLIP_MARKER = "flip a coin";
    private static final String BOTH_ACTIVE_MARKER = "both active";

    /**
     * Applies the secondary special condition described by the attack's effect text (if any)
     * to the defending Pokemon (and to the attacker too when the text affects "Both Active
     * Pokemon", e.g. Inkay's Mind Wave in xy1). Text is matched heuristically against the
     * Pokemon TCG API's known phrasing ("... is now Poisoned/Burned/Paralyzed/Asleep/Confused.")
     * and respects a "Flip a coin. If heads, ..." prefix when present.
     */
    public void applyAttackEffect(AttackContext context) {
        if (context.isAttackFailed()) {
            return;
        }

        String effectText = context.getEffectText();
        SpecialCondition condition = detectCondition(effectText);
        if (condition == null) {
            return;
        }

        if (requiresCoinFlip(effectText)) {
            boolean isHeads = coinFlipper.flipCoin();
            context.getEvents().add(new GameEvent("COIN_FLIP", "Attack effect flip: " + (isHeads ? "HEADS" : "TAILS"), context.getAttackerPlayer().getUserId()));
            if (!isHeads) {
                return;
            }
        }

        if (affectsBothActivePokemon(effectText)) {
            applyConditionIfPresent(context.getAttackerPlayer(), context.getActiveAttacker(), condition);
        }
        applyConditionIfPresent(context.getDefenderPlayer(), context.getActiveDefender(), condition);
    }

    private void applyConditionIfPresent(PlayerState player, PokemonInPlay pokemon, SpecialCondition condition) {
        if (pokemon != null && !pokemon.isImmuneToAttacks()) {
            applyCondition(player, pokemon, condition);
        }
    }

    private boolean hasSweetVeilActive(PlayerState player, PokemonInPlay pokemon) {
        if (player == null || pokemon == null) {
            return false;
        }
        boolean hasFairyEnergy = pokemon.getAttachedEnergies().stream()
                .anyMatch(energy -> energy.getCardDefinition() != null
                        && energy.getCardDefinition().getSupertype() == ar.edu.utn.frc.tup.piii.enums.CardSupertype.ENERGY
                        && energy.getCardDefinition().getEnergyType() == ar.edu.utn.frc.tup.piii.enums.EnergyType.FAIRY);
        if (!hasFairyEnergy) {
            return false;
        }
        return player.getActivePokemon() != null && "Slurpuff".equalsIgnoreCase(player.getActivePokemon().getBaseCard().getCardDefinition().getName())
                || player.getBench().stream().anyMatch(p -> p.getBaseCard() != null && p.getBaseCard().getCardDefinition() != null
                        && "Slurpuff".equalsIgnoreCase(p.getBaseCard().getCardDefinition().getName()));
    }

    private boolean affectsBothActivePokemon(String effectText) {
        return effectText.toLowerCase().contains(BOTH_ACTIVE_MARKER);
    }

    private SpecialCondition detectCondition(String effectText) {
        if (effectText == null || effectText.isBlank()) {
            return null;
        }
        String lowerCaseText = effectText.toLowerCase();
        if (lowerCaseText.contains("poisoned")) {
            return SpecialCondition.POISONED;
        }
        if (lowerCaseText.contains("burned")) {
            return SpecialCondition.BURNED;
        }
        if (lowerCaseText.contains("paralyzed")) {
            return SpecialCondition.PARALYZED;
        }
        if (lowerCaseText.contains("asleep")) {
            return SpecialCondition.ASLEEP;
        }
        if (lowerCaseText.contains("confused")) {
            return SpecialCondition.CONFUSED;
        }
        return null;
    }

    private boolean requiresCoinFlip(String effectText) {
        return effectText.toLowerCase().contains(COIN_FLIP_MARKER);
    }

    public void processPreAttackStatus(AttackContext context) {
        PokemonInPlay attacker = context.getActiveAttacker();

        if (attacker.getConditions().contains(SpecialCondition.ASLEEP) || 
            attacker.getConditions().contains(SpecialCondition.PARALYZED)) {
            // Cannot attack if asleep or paralyzed
            context.setAttackFailed(true);
            context.setTurnEnded(true);
            return;
        }

        if (attacker.getConditions().contains(SpecialCondition.CONFUSED)) {
            boolean isHeads = coinFlipper.flipCoin();
            context.getEvents().add(new GameEvent("COIN_FLIP", "Confusion flip: " + (isHeads ? "HEADS" : "TAILS"), context.getAttackerPlayer().getUserId()));
            if (!isHeads) {
                // TAILS -> Attack fails, attacker receives 3 damage counters, turn ends.
                context.setAttackFailed(true);
                context.setTurnEnded(true);
                attacker.takeDamage(3); // 3 damage counters = 30 damage
            }
        }
    }
}
