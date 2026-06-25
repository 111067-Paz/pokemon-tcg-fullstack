package ar.edu.utn.frc.tup.piii.services.game.action.effect;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.SpecialCondition;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.rule.RuleViolation;
import ar.edu.utn.frc.tup.piii.services.game.rule.ValidationResult;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Strategy to handle Inkay's "Upside-Down Evolution" Ability:
 * Once during your turn (before your attack), if this Pokémon is Confused,
 * you may search your deck for 1 card that evolves from this Pokémon (Malamar)
 * and put it onto this Pokémon to evolve it. Then shuffle your deck.
 */
@Component
public class UpsideDownEvolutionStrategy implements CardEffectStrategy {

    @Override
    public void execute(GameState state, Long playerId, CardDTO card, UUID targetId) {
        execute(state, playerId, card, targetId, null);
    }

    @Override
    public void execute(GameState state, Long playerId, CardDTO card, UUID targetId, UUID sourceId) {
        PlayerState player = state.getPlayer1State().getUserId().equals(playerId)
                ? state.getPlayer1State()
                : state.getPlayer2State();

        PokemonInPlay target = findInkayInPlay(player, targetId).orElse(null);
        if (target == null) {
            return;
        }

        CardInstance evolutionCard = null;
        for (CardInstance ci : player.getDeck()) {
            CardDTO def = ci.getCardDefinition();
            if (def != null && def.getSupertype() == CardSupertype.POKEMON) {
                String evolvesFrom = def.getEvolvesFrom();
                if (evolvesFrom != null && evolvesFrom.equalsIgnoreCase("Inkay")) {
                    evolutionCard = ci;
                    break;
                }
            }
        }

        if (evolutionCard != null) {
            player.getDeck().remove(evolutionCard);

            if (target.getPreEvolutions() == null) {
                target.setPreEvolutions(new ArrayList<>());
            }
            target.getPreEvolutions().add(target.getBaseCard());
            target.setBaseCard(evolutionCard);
            target.getConditions().clear(); // Evolution removes all special conditions (including Confused)

            int maxHp = evolutionCard.getCardDefinition().getHp() != null
                    ? evolutionCard.getCardDefinition().getHp()
                    : 100;
            target.setCurrentHp(Math.max(0, maxHp - (target.getDamageCounters() * 10)));
            target.setTurnEnteredPlay(state.getTurnNumber());

            // Shuffle deck
            List<CardInstance> deckList = new ArrayList<>(player.getDeck());
            Collections.shuffle(deckList);
            player.getDeck().clear();
            player.getDeck().addAll(deckList);
        }
    }

    @Override
    public ValidationResult validate(GameState state, Long playerId, CardDTO card, UUID targetId, UUID sourceId) {
        PlayerState player = state.getPlayer1State().getUserId().equals(playerId)
                ? state.getPlayer1State()
                : state.getPlayer2State();

        Optional<PokemonInPlay> targetOpt = findInkayInPlay(player, targetId);
        if (targetOpt.isEmpty()) {
            return ValidationResult.fail(RuleViolation.INVALID_TARGET, "No Inkay found in play to evolve.");
        }

        PokemonInPlay target = targetOpt.get();
        if (!target.getConditions().contains(SpecialCondition.CONFUSED)) {
            return ValidationResult.fail(RuleViolation.INVALID_TARGET, "Inkay must be Confused to use Upside-Down Evolution.");
        }

        boolean hasEvolution = player.getDeck().stream()
                .map(CardInstance::getCardDefinition)
                .filter(java.util.Objects::nonNull)
                .filter(def -> def.getSupertype() == CardSupertype.POKEMON)
                .anyMatch(def -> def.getEvolvesFrom() != null && def.getEvolvesFrom().equalsIgnoreCase("Inkay"));

        if (!hasEvolution) {
            return ValidationResult.fail(RuleViolation.DECK_EMPTY, "No card that evolves from Inkay was found in your deck.");
        }

        return ValidationResult.ok();
    }

    @Override
    public boolean supports(CardDTO card) {
        if (card == null || !"Inkay".equalsIgnoreCase(card.getName())) {
            return false;
        }
        if (card.getAbilities() == null) {
            return false;
        }
        return card.getAbilities().stream()
                .anyMatch(ability -> "Upside-Down Evolution".equalsIgnoreCase(ability.getName())
                        || "Evolución Bocabajo".equalsIgnoreCase(ability.getName()));
    }

    private Optional<PokemonInPlay> findInkayInPlay(PlayerState player, UUID targetId) {
        if (targetId != null) {
            if (player.getActivePokemon() != null && targetId.equals(player.getActivePokemon().getInPlayId())) {
                return Optional.of(player.getActivePokemon());
            }
            return player.getBench().stream()
                    .filter(pip -> targetId.equals(pip.getInPlayId()))
                    .findFirst();
        }

        // Fallback: look for a Confused Inkay in play
        if (player.getActivePokemon() != null
                && player.getActivePokemon().getBaseCard() != null
                && player.getActivePokemon().getBaseCard().getCardDefinition() != null
                && "Inkay".equalsIgnoreCase(player.getActivePokemon().getBaseCard().getCardDefinition().getName())
                && player.getActivePokemon().getConditions().contains(SpecialCondition.CONFUSED)) {
            return Optional.of(player.getActivePokemon());
        }

        return player.getBench().stream()
                .filter(pip -> pip.getBaseCard() != null
                        && pip.getBaseCard().getCardDefinition() != null
                        && "Inkay".equalsIgnoreCase(pip.getBaseCard().getCardDefinition().getName())
                        && pip.getConditions().contains(SpecialCondition.CONFUSED))
                .findFirst();
    }
}
