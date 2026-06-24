package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.rule.ValidationResult;
import ar.edu.utn.frc.tup.piii.services.game.rule.RuleViolation;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.UUID;

/**
 * Strategy to handle bench damage effects (e.g., Greninja's Water Shuriken).
 */
@Component
public class BenchDamageStrategy implements CardEffectStrategy {

    @Override
    public void execute(GameState state, Long playerId, CardDTO card, UUID targetId) {
        execute(state, playerId, card, targetId, null);
    }

    @Override
    public void execute(GameState state, Long playerId, CardDTO card, UUID targetId, UUID sourceId) {
        PlayerState player = state.getPlayer1State().getUserId().equals(playerId) 
                ? state.getPlayer1State() 
                : state.getPlayer2State();

        PlayerState opponent = state.getPlayer1State().getUserId().equals(playerId) 
                ? state.getPlayer2State() 
                : state.getPlayer1State();

        // 1. Discard a Water Energy from hand to pay the cost
        CardInstance waterEnergy = player.getHand().stream()
                .filter(c -> c.getCardDefinition().getSupertype() == CardSupertype.ENERGY 
                        && c.getCardDefinition().getEnergyType() == EnergyType.WATER)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No Water Energy in hand to pay the cost."));
        
        player.getHand().remove(waterEnergy);
        player.getDiscardPile().add(waterEnergy);

        // 2. Find selected target in opponent's field
        PokemonInPlay target = null;
        if (targetId != null) {
            if (opponent.getActivePokemon() != null && targetId.equals(opponent.getActivePokemon().getInPlayId())) {
                target = opponent.getActivePokemon();
            } else {
                target = opponent.getBench().stream()
                        .filter(p -> targetId.equals(p.getInPlayId()))
                        .findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("Selected target Pokemon not found in play."));
            }
        } else {
            target = opponent.getActivePokemon();
        }

        if (target != null) {
            target.takeDamage(3);
        }

        // 3. Track ability use per Greninja instance
        if (sourceId != null) {
            if (state.getTurnFlags().getUsedAbilityPokemonIds() == null) {
                state.getTurnFlags().setUsedAbilityPokemonIds(new ArrayList<>());
            }
            state.getTurnFlags().getUsedAbilityPokemonIds().add(sourceId);
        }
    }

    @Override
    public ValidationResult validate(GameState state, Long playerId, CardDTO card, UUID targetId, UUID sourceId) {
        // 1. Check once-per-turn per Greninja instance restriction
        if (sourceId != null && state.getTurnFlags().getUsedAbilityPokemonIds() != null
                && state.getTurnFlags().getUsedAbilityPokemonIds().contains(sourceId)) {
            return ValidationResult.fail(RuleViolation.ALREADY_USED_ABILITY, "This Greninja has already used its ability this turn.");
        }

        // 2. Check if player has a Water Energy in hand to discard
        PlayerState player = state.getPlayer1State().getUserId().equals(playerId)
                ? state.getPlayer1State()
                : state.getPlayer2State();

        boolean hasWaterEnergy = player.getHand().stream()
                .anyMatch(c -> c.getCardDefinition().getSupertype() == CardSupertype.ENERGY 
                        && c.getCardDefinition().getEnergyType() == EnergyType.WATER);

        if (!hasWaterEnergy) {
            return ValidationResult.fail(RuleViolation.INSUFFICIENT_ENERGY, "No Water Energy in hand to pay the cost.");
        }

        // 3. Validate target exists on opponent's field
        PlayerState opponent = state.getPlayer1State().getUserId().equals(playerId)
                ? state.getPlayer2State()
                : state.getPlayer1State();

        boolean targetValid = false;
        if (targetId != null) {
            if (opponent.getActivePokemon() != null && targetId.equals(opponent.getActivePokemon().getInPlayId())) {
                targetValid = true;
            } else {
                targetValid = opponent.getBench().stream()
                        .anyMatch(p -> targetId.equals(p.getInPlayId()));
            }
        } else {
            targetValid = opponent.getActivePokemon() != null;
        }

        if (!targetValid) {
            return ValidationResult.fail(RuleViolation.INVALID_TARGET, "Selected target Pokemon not found in play.");
        }

        return ValidationResult.ok();
    }

    @Override
    public boolean isTurnLimitBypassed() {
        return true;
    }

    @Override
    public boolean supports(CardDTO card) {
        return card != null && "Greninja".equalsIgnoreCase(card.getName());
    }
}
