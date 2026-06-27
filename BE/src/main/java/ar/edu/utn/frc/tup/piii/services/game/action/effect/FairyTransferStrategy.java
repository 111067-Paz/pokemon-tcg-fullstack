package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.rule.RuleViolation;
import ar.edu.utn.frc.tup.piii.services.game.rule.ValidationResult;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

/**
 * Strategy to handle Aromatisse's "Fairy Transfer" Ability:
 * As often as you like during your turn (before your attack),
 * you may move a Fairy Energy attached to 1 of your Pokémon to another of your Pokémon.
 */
@Component
public class FairyTransferStrategy implements CardEffectStrategy {

    @Override
    public void execute(GameState state, Long playerId, CardDTO card, UUID targetId) {
        // Handled via the overloaded execute method
    }

    @Override
    public void execute(GameState state, Long playerId, CardDTO card, UUID targetId, UUID sourceId) {
        PlayerState player = state.getPlayer1State().getUserId().equals(playerId)
                ? state.getPlayer1State()
                : state.getPlayer2State();

        if (sourceId == null || targetId == null) {
            return;
        }

        PokemonInPlay sourcePokemon = findPokemonInPlay(player, sourceId).orElse(null);
        PokemonInPlay targetPokemon = findPokemonInPlay(player, targetId).orElse(null);

        if (sourcePokemon != null && targetPokemon != null) {
            // Find a Fairy Energy attached to source
            Optional<CardInstance> fairyEnergyOpt = sourcePokemon.getAttachedEnergies().stream()
                    .filter(energy -> energy.getCardDefinition() != null
                            && energy.getCardDefinition().getSupertype() == CardSupertype.ENERGY
                            && energy.getCardDefinition().getEnergyType() == EnergyType.FAIRY)
                    .findFirst();

            if (fairyEnergyOpt.isPresent()) {
                CardInstance energy = fairyEnergyOpt.get();
                sourcePokemon.getAttachedEnergies().remove(energy);
                targetPokemon.getAttachedEnergies().add(energy);
            }
        }
    }

    @Override
    public ValidationResult validate(GameState state, Long playerId, CardDTO card, UUID targetId, UUID sourceId) {
        PlayerState player = state.getPlayer1State().getUserId().equals(playerId)
                ? state.getPlayer1State()
                : state.getPlayer2State();

        if (sourceId == null || targetId == null) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Fairy Transfer requires specifying both source and target Pokemon.");
        }
        Optional<PokemonInPlay> sourcePokemonOpt = findPokemonInPlay(player, sourceId);
        Optional<PokemonInPlay> targetPokemonOpt = findPokemonInPlay(player, targetId);
        if (sourcePokemonOpt.isEmpty() || targetPokemonOpt.isEmpty()) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Source or target Pokemon is not in play.");
        }

        PokemonInPlay sourcePokemon = sourcePokemonOpt.get();
        boolean hasFairyEnergy = sourcePokemon.getAttachedEnergies().stream()
                .anyMatch(energy -> energy.getCardDefinition() != null
                        && energy.getCardDefinition().getSupertype() == CardSupertype.ENERGY
                        && energy.getCardDefinition().getEnergyType() == EnergyType.FAIRY);
        if (!hasFairyEnergy) {
            return ValidationResult.fail(RuleViolation.INSUFFICIENT_ENERGY, "Source Pokemon does not have any Fairy Energy attached.");
        }

        return ValidationResult.ok();
    }

    @Override
    public boolean isTurnLimitBypassed() {
        return true;
    }

    @Override
    public boolean supports(CardDTO card) {
        return card != null && "Aromatisse".equalsIgnoreCase(card.getName());
    }

    private Optional<PokemonInPlay> findPokemonInPlay(PlayerState player, UUID inPlayId) {
        if (player.getActivePokemon() != null && inPlayId.equals(player.getActivePokemon().getInPlayId())) {
            return Optional.of(player.getActivePokemon());
        }
        return player.getBench().stream()
                .filter(pip -> inPlayId.equals(pip.getInPlayId()))
                .findFirst();
    }
}
