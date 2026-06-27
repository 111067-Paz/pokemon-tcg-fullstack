package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import ar.edu.utn.frc.tup.piii.services.game.rule.RuleViolation;
import ar.edu.utn.frc.tup.piii.services.game.rule.ValidationResult;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Optional;
import java.util.UUID;

/**
 * Strategy to handle Aegislash's "Stance Change" Ability:
 * Once during your turn (before your attack), you may switch this Pokémon
 * with an Aegislash in your hand.
 */
@Component
public class StanceChangeStrategy implements CardEffectStrategy {

    @Override
    public void execute(GameState state, Long playerId, CardDTO card, UUID targetId) {
        execute(state, playerId, card, targetId, null);
    }

    @Override
    public void execute(GameState state, Long playerId, CardDTO card, UUID targetId, UUID sourceId) {
        PlayerState player = state.getPlayer1State().getUserId().equals(playerId)
                ? state.getPlayer1State()
                : state.getPlayer2State();
        if (player == null || targetId == null) {
            return;
        }

        UUID sourceUuid = resolveSourceUuid(state, player, sourceId);
        if (sourceUuid == null) {
            return;
        }

        PokemonInPlay sourcePokemon = findPokemonInPlay(player, sourceUuid).orElse(null);
        if (sourcePokemon == null) {
            return;
        }

        // Find the target card in player's hand
        CardInstance handCard = player.getHand().stream()
                .filter(c -> targetId.equals(c.getInstanceId()))
                .findFirst()
                .orElse(null);

        if (handCard != null) {
            CardInstance oldCard = sourcePokemon.getBaseCard();
            
            // Swap the base card of the Pokemon in play
            sourcePokemon.setBaseCard(handCard);

            // Swap cards in hand: remove the new one, add the old one
            player.getHand().remove(handCard);
            player.getHand().add(oldCard);

            // Mark ability as used for this specific Pokemon
            if (state.getTurnFlags().getUsedAbilityPokemonIds() == null) {
                state.getTurnFlags().setUsedAbilityPokemonIds(new ArrayList<>());
            }
            state.getTurnFlags().getUsedAbilityPokemonIds().add(sourceUuid);
        }
    }

    @Override
    public ValidationResult validate(GameState state, Long playerId, CardDTO card, UUID targetId, UUID sourceId) {
        PlayerState player = state.getPlayer1State().getUserId().equals(playerId)
                ? state.getPlayer1State()
                : state.getPlayer2State();
        if (player == null) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Player not found.");
        }

        if (targetId == null) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Stance Change requires selecting an Aegislash card from your hand.");
        }

        UUID sourceUuid = resolveSourceUuid(state, player, sourceId);
        if (sourceUuid == null) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Pokemon source of Stance Change is not in play.");
        }

        PokemonInPlay sourcePokemon = findPokemonInPlay(player, sourceUuid).orElse(null);
        if (sourcePokemon == null) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Pokemon source of Stance Change is not in play.");
        }

        // Check if this Pokemon already used its ability this turn
        if (state.getTurnFlags().getUsedAbilityPokemonIds() != null
                && state.getTurnFlags().getUsedAbilityPokemonIds().contains(sourceUuid)) {
            return ValidationResult.fail(RuleViolation.ALREADY_USED_ABILITY, "This Pokémon has already used its ability this turn.");
        }

        // Find the card in player's hand
        CardInstance handCard = player.getHand().stream()
                .filter(c -> targetId.equals(c.getInstanceId()))
                .findFirst()
                .orElse(null);

        if (handCard == null) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Selected card is not in your hand.");
        }

        CardDTO handCardDef = handCard.getCardDefinition();
        if (handCardDef == null || !"Aegislash".equalsIgnoreCase(handCardDef.getName())) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Selected card is not Aegislash.");
        }

        return ValidationResult.ok();
    }

    @Override
    public boolean isTurnLimitBypassed() {
        return true;
    }

    @Override
    public boolean supports(CardDTO card) {
        if (card == null || card.getAbilities() == null) {
            return false;
        }
        return card.getAbilities().stream()
                .anyMatch(a -> "Stance Change".equalsIgnoreCase(a.getName())
                        || "Cambio de Táctica".equalsIgnoreCase(a.getName()));
    }

    private UUID resolveSourceUuid(GameState state, PlayerState player, UUID sourceId) {
        if (sourceId != null) {
            return sourceId;
        }
        PokemonInPlay active = player.getActivePokemon();
        if (active != null && active.getBaseCard() != null && active.getBaseCard().getCardDefinition() != null
                && "Aegislash".equalsIgnoreCase(active.getBaseCard().getCardDefinition().getName())
                && (state.getTurnFlags().getUsedAbilityPokemonIds() == null || !state.getTurnFlags().getUsedAbilityPokemonIds().contains(active.getInPlayId()))) {
            return active.getInPlayId();
        }
        if (player.getBench() != null) {
            for (PokemonInPlay benchPip : player.getBench()) {
                if (benchPip.getBaseCard() != null && benchPip.getBaseCard().getCardDefinition() != null
                        && "Aegislash".equalsIgnoreCase(benchPip.getBaseCard().getCardDefinition().getName())
                        && (state.getTurnFlags().getUsedAbilityPokemonIds() == null || !state.getTurnFlags().getUsedAbilityPokemonIds().contains(benchPip.getInPlayId()))) {
                    return benchPip.getInPlayId();
                }
            }
        }
        return null;
    }

    private Optional<PokemonInPlay> findPokemonInPlay(PlayerState player, UUID inPlayId) {
        if (player.getActivePokemon() != null && inPlayId.equals(player.getActivePokemon().getInPlayId())) {
            return Optional.of(player.getActivePokemon());
        }
        if (player.getBench() != null) {
            return player.getBench().stream()
                    .filter(pip -> inPlayId.equals(pip.getInPlayId()))
                    .findFirst();
        }
        return Optional.empty();
    }
}
