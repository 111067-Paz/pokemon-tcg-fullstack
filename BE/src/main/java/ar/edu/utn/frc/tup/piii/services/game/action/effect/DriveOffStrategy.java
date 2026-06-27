package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.rule.RuleViolation;
import ar.edu.utn.frc.tup.piii.services.game.rule.ValidationResult;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.UUID;

/**
 * Strategy to handle Swellow's "Drive Off" Ability:
 * Once during your turn (before your attack), you may have your opponent switch
 * his or her Active Pokémon with 1 of his or her Benched Pokémon.
 */
@Component
public class DriveOffStrategy implements CardEffectStrategy {

    @Override
    public void execute(GameState state, Long playerId, CardDTO card, UUID targetId) {
        execute(state, playerId, card, targetId, null);
    }

    @Override
    public void execute(GameState state, Long playerId, CardDTO card, UUID targetId, UUID sourceId) {
        PlayerState opponent = state.getPlayer1State().getUserId().equals(playerId)
                ? state.getPlayer2State()
                : state.getPlayer1State();

        PokemonInPlay currentActive = opponent.getActivePokemon();
        if (currentActive == null || opponent.getBench().isEmpty()) {
            return;
        }

        // Resolve target
        PokemonInPlay target = null;
        if (targetId != null) {
            target = opponent.getBench().stream()
                    .filter(p -> targetId.equals(p.getInPlayId()))
                    .findFirst()
                    .orElse(opponent.getBench().get(0));
        } else {
            target = opponent.getBench().get(0);
        }

        // Perform switch
        currentActive.setActive(false);
        target.setActive(true);

        opponent.getBench().remove(target);
        opponent.getBench().add(currentActive);
        opponent.setActivePokemon(target);

        // Record ability use
        if (sourceId != null) {
            if (state.getTurnFlags().getUsedAbilityPokemonIds() == null) {
                state.getTurnFlags().setUsedAbilityPokemonIds(new ArrayList<>());
            }
            state.getTurnFlags().getUsedAbilityPokemonIds().add(sourceId);
        }
    }

    @Override
    public ValidationResult validate(GameState state, Long playerId, CardDTO card, UUID targetId, UUID sourceId) {
        // 1. Check once per turn per Swellow instance restriction
        if (sourceId != null && state.getTurnFlags().getUsedAbilityPokemonIds() != null
                && state.getTurnFlags().getUsedAbilityPokemonIds().contains(sourceId)) {
            return ValidationResult.fail(RuleViolation.ALREADY_USED_ABILITY, "This Swellow has already used its ability this turn.");
        }

        // 2. Validate opponent has benched Pokemon to switch with
        PlayerState opponent = state.getPlayer1State().getUserId().equals(playerId)
                ? state.getPlayer2State()
                : state.getPlayer1State();

        if (opponent.getBench().isEmpty()) {
            return ValidationResult.fail(RuleViolation.INVALID_TARGET, "Opponent has no benched Pokémon to switch with.");
        }

        // 3. If targetId is provided, validate it exists in opponent's bench
        if (targetId != null) {
            boolean targetValid = opponent.getBench().stream()
                    .anyMatch(p -> targetId.equals(p.getInPlayId()));
            if (!targetValid) {
                return ValidationResult.fail(RuleViolation.INVALID_TARGET, "Selected target Pokemon is not on opponent's bench.");
            }
        }

        return ValidationResult.ok();
    }

    @Override
    public boolean isTurnLimitBypassed() {
        return true;
    }

    @Override
    public boolean supports(CardDTO card) {
        return card != null && "Swellow".equalsIgnoreCase(card.getName());
    }
}
