package ar.edu.utn.frc.tup.piii.services.game.rule;

import ar.edu.utn.frc.tup.piii.dtos.card.AbilityDTO;
import ar.edu.utn.frc.tup.piii.dtos.card.AttackDTO;
import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.EnergyType;
import ar.edu.utn.frc.tup.piii.enums.PokemonStage;
import ar.edu.utn.frc.tup.piii.enums.SpecialCondition;
import ar.edu.utn.frc.tup.piii.enums.TrainerSubtype;
import ar.edu.utn.frc.tup.piii.services.game.*;
import ar.edu.utn.frc.tup.piii.services.game.action.*;
import ar.edu.utn.frc.tup.piii.services.game.action.effect.CardEffectStrategy;
import ar.edu.utn.frc.tup.piii.services.game.action.effect.CardEffectStrategyResolver;
import ar.edu.utn.frc.tup.piii.services.game.setup.MulliganService;
import ar.edu.utn.frc.tup.piii.services.game.turn.TurnManager;
import ar.edu.utn.frc.tup.piii.services.game.turn.TurnPhaseState;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class RuleValidator {

    private final TurnManager turnManager;
    private final MulliganService mulliganService;
    private final CardEffectStrategyResolver cardEffectStrategyResolver;

    /**
     * Validates a complete game action against the current state and player.
     */
    public ValidationResult validateAction(GameState state, Long playerId, GameAction action) {
        if (action instanceof ResolveMulligan) {
            return validateResolveMulligan(state, playerId);
        }

        if (action instanceof SetupPlacement placement) {
            return validateSetupPlacement(state, placement, playerId);
        }

        if (action instanceof Surrender) {
            return validateSurrender(state, playerId);
        }

        // 1. Validate Active Player
        if (!Objects.equals(state.getActivePlayerId(), playerId)) {
            return ValidationResult.fail(RuleViolation.NOT_YOUR_TURN, "It is not your turn.");
        }

        TurnPhaseState phaseState = turnManager.currentPhaseState(state);
        PlayerState player = getPlayerState(state, playerId);

        // 2. Validate Action based on Current Phase State Capabilities
        boolean allowedByPhase = switch (action) {
            case DrawCard ignored -> phaseState.canDraw();
            case PlayBasicPokemon ignored -> phaseState.canPlayBasicPokemon();
            case EvolvePokemon ignored -> phaseState.canEvolve();
            case AttachEnergy ignored -> phaseState.canAttachEnergy();
            case PlayItem ignored -> phaseState.canPlayTrainer();
            case PlaySupporter ignored -> phaseState.canPlayTrainer();
            case PlayStadium ignored -> phaseState.canPlayTrainer();
            case AttachTool ignored -> phaseState.canPlayTrainer();
            case Retreat ignored -> phaseState.canRetreat();
            case UseAbility ignored -> phaseState.canUseAbility();
            case DeclareAttack ignored -> phaseState.canAttack();
            case EndTurn ignored -> phaseState.canEndTurn() || (player != null && player.getActivePokemon() == null);
            default -> false;
        };

        if (!allowedByPhase) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "This action is not allowed in the current phase: " + state.getTurnPhase());
        }

        // 3. Delegate to Specific Validation Routine
        return switch (action) {
            case DrawCard ignored -> validateDrawCard(state, playerId);
            case PlayBasicPokemon act -> validatePlayBasicPokemon(state, act, playerId);
            case EvolvePokemon act -> validateEvolve(state, act, playerId);
            case AttachEnergy act -> validateAttachEnergy(state, act, playerId);
            case PlayItem act -> validatePlayTrainer(state, act.cardId(), TrainerSubtype.ITEM, playerId);
            case PlaySupporter act -> validatePlayTrainer(state, act.cardId(), TrainerSubtype.SUPPORTER, playerId);
            case PlayStadium act -> validatePlayTrainer(state, act.cardId(), TrainerSubtype.STADIUM, playerId);
            case AttachTool act -> validatePlayTrainer(state, act.cardId(), TrainerSubtype.POKEMON_TOOL, playerId);
            case Retreat act -> validateRetreat(state, act, playerId);
            case DeclareAttack act -> validateDeclareAttack(state, act, playerId);
            case EndTurn ignored -> ValidationResult.ok();
            case UseAbility act -> validateUseAbility(state, act, playerId);
            default -> ValidationResult.fail(RuleViolation.WRONG_PHASE, "Unknown action type.");
        };
    }

    public ValidationResult validateDrawCard(GameState state, Long playerId) {
        PlayerState player = getPlayerState(state, playerId);
        if (player.getDeck().isEmpty()) {
            return ValidationResult.fail(RuleViolation.DECK_EMPTY, "Your deck is empty. You cannot draw.");
        }
        if (state.getTurnFlags().isHasDrawn()) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "You have already drawn a card this turn.");
        }
        return ValidationResult.ok();
    }

    public ValidationResult validatePlayBasicPokemon(GameState state, PlayBasicPokemon action, Long playerId) {
        PlayerState player = getPlayerState(state, playerId);
        
        // Find card in hand
        Optional<CardInstance> handCardOpt = findCardInHand(player, action.cardId());
        if (handCardOpt.isEmpty()) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "The selected card is not in your hand.");
        }

        CardDTO card = handCardOpt.get().getCardDefinition();
        if (card.getSupertype() != CardSupertype.POKEMON) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Selected card is not a Pokemon.");
        }

        boolean isBasic = card.getSubtypes() != null && card.getSubtypes().stream().anyMatch(s -> s.equalsIgnoreCase("Basic"));
        if (!isBasic) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Only Basic Pokemon can be placed on the bench/active slot.");
        }

        // Bench limit validation
        if (player.getBench().size() >= 5) {
            return ValidationResult.fail(RuleViolation.BENCH_FULL, "Your bench is full (maximum 5 Pokemon).");
        }

        return ValidationResult.ok();
    }

    public ValidationResult validateEvolve(GameState state, EvolvePokemon action, Long playerId) {
        PlayerState player = getPlayerState(state, playerId);

        // Find card in hand
        Optional<CardInstance> handCardOpt = findCardInHand(player, action.cardId());
        if (handCardOpt.isEmpty()) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "The selected card is not in your hand.");
        }

        CardDTO card = handCardOpt.get().getCardDefinition();
        if (card.getSupertype() != CardSupertype.POKEMON) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Selected card is not a Pokemon.");
        }

        if (card.getStage() == PokemonStage.BASIC) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Basic Pokemon cannot be used for evolution.");
        }

        // Find target Pokemon in play
        Optional<PokemonInPlay> targetOpt = findPokemonInPlay(player, action.targetPokemonId());
        if (targetOpt.isEmpty()) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Target Pokemon is not in play.");
        }
        PokemonInPlay target = targetOpt.get();

        // Check first turn of game or active player's first turn (e.g. Turn 2 for player 2)
        boolean isFirstTurn = state.isFirstTurnOfGame() || (state.getTurnNumber() == 2 && Objects.equals(playerId, state.getPlayer2State().getUserId()));
        if (isFirstTurn) {
            return ValidationResult.fail(RuleViolation.CANNOT_EVOLVE_FIRST_TURN, "You cannot evolve a Pokemon on the first turn of the game.");
        }

        // Check if target was placed this turn
        if (target.getTurnEnteredPlay() == state.getTurnNumber()) {
            return ValidationResult.fail(RuleViolation.CANNOT_EVOLVE_YET, "You cannot evolve a Pokemon on the turn it was put into play.");
        }

        // Check evolvesFrom
        String evolvesFrom = card.getEvolvesFrom();
        String targetName = target.getBaseCard().getCardDefinition().getName();
        if (evolvesFrom == null || !evolvesFrom.equalsIgnoreCase(targetName)) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Selected evolution card does not evolve from the target Pokemon.");
        }

        return ValidationResult.ok();
    }

    public ValidationResult validateAttachEnergy(GameState state, AttachEnergy action, Long playerId) {
        if (state.getTurnFlags().isHasAttachedEnergy()) {
            return ValidationResult.fail(RuleViolation.ALREADY_ATTACHED_ENERGY, "You have already attached energy this turn.");
        }

        PlayerState player = getPlayerState(state, playerId);

        // Energy card must be in hand
        Optional<CardInstance> handCardOpt = findCardInHand(player, action.energyCardId());
        if (handCardOpt.isEmpty()) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Energy card is not in your hand.");
        }

        CardDTO energyCard = handCardOpt.get().getCardDefinition();
        if (energyCard.getSupertype() != CardSupertype.ENERGY) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Selected card is not an Energy card.");
        }

        // Target Pokemon must be in play
        Optional<PokemonInPlay> targetOpt = findPokemonInPlay(player, action.targetPokemonId());
        if (targetOpt.isEmpty()) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Target Pokemon is not in play.");
        }

        return ValidationResult.ok();
    }

    public ValidationResult validatePlayTrainer(GameState state, String cardId, TrainerSubtype expectedSubtype, Long playerId) {
        PlayerState player = getPlayerState(state, playerId);

        // Card must be in hand
        Optional<CardInstance> handCardOpt = findCardInHand(player, cardId);
        if (handCardOpt.isEmpty()) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Trainer card is not in your hand.");
        }

        CardDTO card = handCardOpt.get().getCardDefinition();
        if (card.getSupertype() != CardSupertype.TRAINER) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Selected card is not a Trainer card.");
        }

        if (card.getTrainerSubtype() != expectedSubtype) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Selected Trainer subtype mismatch.");
        }

        // Supporter limit: 1 per turn
        if (expectedSubtype == TrainerSubtype.SUPPORTER && state.getTurnFlags().isHasPlayedSupporter()) {
            return ValidationResult.fail(RuleViolation.ALREADY_PLAYED_SUPPORTER, "You have already played a Supporter card this turn.");
        }

        // Supporter blocked by Krookodile's Bother
        if (expectedSubtype == TrainerSubtype.SUPPORTER && player.isSupporterBlocked()) {
            return ValidationResult.fail(RuleViolation.BLOCKED_BY_ABILITY, "You cannot play Supporter cards this turn due to Bother.");
        }

        // Stadium limit: 1 per turn
        if (expectedSubtype == TrainerSubtype.STADIUM && state.getTurnFlags().isHasPlayedStadium()) {
            return ValidationResult.fail(RuleViolation.ALREADY_PLAYED_STADIUM, "You have already played a Stadium card this turn.");
        }

        // Forest's Curse (Trevenant): while the opponent's Active Pokemon has this ability,
        // this player cannot play any Item card.
        if (expectedSubtype == TrainerSubtype.ITEM) {
            PokemonInPlay opponentActive = getOpponentPlayerState(state, playerId).getActivePokemon();
            if (hasAbility(opponentActive, "Forest's Curse")) {
                return ValidationResult.fail(RuleViolation.BLOCKED_BY_ABILITY,
                        "Opponent's Trevenant prevents you from playing Item cards (Forest's Curse).");
            }
        }

        // Verify that a strategy exists for this card to prevent crashes
        if (!cardEffectStrategyResolver.hasStrategyFor(card)) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE,
                    "No card effect strategy found for card: " + card.getName());
        }

        return ValidationResult.ok();
    }

    public ValidationResult validateRetreat(GameState state, Retreat action, Long playerId) {
        PlayerState player = getPlayerState(state, playerId);
        PokemonInPlay active = player.getActivePokemon();

        if (active != null) {
            if (state.getTurnFlags().isHasRetreated()) {
                return ValidationResult.fail(RuleViolation.ALREADY_RETREATED, "You have already retreated a Pokemon this turn.");
            }

            // Paralysis and Sleep prevent retreat
            if (active.getConditions().contains(SpecialCondition.ASLEEP) || active.getConditions().contains(SpecialCondition.PARALYZED)) {
                return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Your Active Pokemon is asleep or paralyzed and cannot retreat.");
            }

            if (active.isRetreatBlocked()) {
                return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Your Active Pokemon cannot retreat due to an effect.");
            }
        }

        // Must have a bench replacement
        Optional<PokemonInPlay> benchOpt = findPokemonInPlay(player, action.replacementPokemonId());
        if (benchOpt.isEmpty() || (active != null && benchOpt.get() == active)) {
            return ValidationResult.fail(RuleViolation.BENCH_POKEMON_REQUIRED, "Selected replacement Pokemon is not on your bench.");
        }

        if (active != null) {
            // Energy Cost Validation
            int cost = getActualRetreatCost(state, active);
            if (cost > 0) {
                int availableRetreatEnergy = 0;
                for (CardInstance ci : active.getAttachedEnergies()) {
                    availableRetreatEnergy += getProvidedEnergies(ci).size();
                }
                if (availableRetreatEnergy < cost) {
                    return ValidationResult.fail(RuleViolation.INSUFFICIENT_ENERGY, "Your Active Pokemon does not have enough energy attached to retreat (requires " + cost + ").");
                }
            }
        }

        return ValidationResult.ok();
    }

    public ValidationResult validateDeclareAttack(GameState state, DeclareAttack action, Long playerId) {
        if (state.isFirstTurnOfGame()) {
            return ValidationResult.fail(RuleViolation.CANNOT_ATTACK_FIRST_TURN, "You cannot attack on the first turn of the game.");
        }

        PlayerState player = getPlayerState(state, playerId);
        PokemonInPlay active = player.getActivePokemon();
        if (active == null) {
            return ValidationResult.fail(RuleViolation.ACTIVE_POKEMON_REQUIRED, "You do not have an Active Pokemon to declare an attack.");
        }

        // Paralysis and Sleep prevent attack
        if (active.getConditions().contains(SpecialCondition.ASLEEP) || active.getConditions().contains(SpecialCondition.PARALYZED)) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Your Active Pokemon is asleep or paralyzed and cannot attack.");
        }

        if (active.isAttackBlocked()) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Your Active Pokemon cannot attack this turn.");
        }

        // Find the attack in the active's card definition
        CardDTO activeCard = active.getBaseCard().getCardDefinition();
        List<AttackDTO> attacks = activeCard.getAttacks();
        if (attacks == null || attacks.isEmpty()) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Your Active Pokemon has no attacks.");
        }

        int index = action.attackIndex();
        if (index < 0 || index >= attacks.size()) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Attack index " + index + " not found on Active Pokemon.");
        }

        if (active.getDisabledAttackIndex() != null && active.getDisabledAttackIndex() == index) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "This attack is disabled this turn due to Torment.");
        }

        AttackDTO attack = attacks.get(index);

        if ("X Blast".equalsIgnoreCase(attack.getName()) && active.getXBlastDisabledTurnsLeft() != null && active.getXBlastDisabledTurnsLeft() > 0) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "This Pokemon cannot use X Blast this turn.");
        }

        if ("King's Shield".equalsIgnoreCase(attack.getName()) && active.getKingsShieldDisabledTurnsLeft() != null && active.getKingsShieldDisabledTurnsLeft() > 0) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "This Pokemon cannot use King's Shield this turn.");
        }

        // Validate energy cost requirements
        List<CardInstance> attached = active.getAttachedEnergies();
        List<ar.edu.utn.frc.tup.piii.enums.EnergyType> cost = attack.getEnergyCost();
        
        if (cost != null && !cost.isEmpty()) {
            // Split requirements: specific types must be satisfied first, colorless last
            java.util.List<ar.edu.utn.frc.tup.piii.enums.EnergyType> specificCosts = cost.stream()
                    .filter(t -> t != ar.edu.utn.frc.tup.piii.enums.EnergyType.COLORLESS)
                    .collect(java.util.stream.Collectors.toList());
            
            long colorlessCount = cost.stream()
                    .filter(t -> t == ar.edu.utn.frc.tup.piii.enums.EnergyType.COLORLESS)
                    .count();

            java.util.List<ar.edu.utn.frc.tup.piii.enums.EnergyType> available = new java.util.ArrayList<>();
            for (CardInstance ci : attached) {
                available.addAll(getProvidedEnergies(ci));
            }

            // 1. Satisfy specific energy types first (with direct match or wildcard/null fallback)
            for (ar.edu.utn.frc.tup.piii.enums.EnergyType required : specificCosts) {
                if (available.remove(required)) {
                    continue;
                }
                // Fallback to wildcard (null)
                if (available.remove(null)) {
                    continue;
                }
                return ValidationResult.fail(RuleViolation.INSUFFICIENT_ENERGY, "Insufficient energy to perform attack: " + attack.getName());
            }

            // 2. Satisfy colorless requirements with any remaining energies
            if (available.size() < colorlessCount) {
                return ValidationResult.fail(RuleViolation.INSUFFICIENT_ENERGY, "Insufficient energy to perform attack: " + attack.getName());
            }
        }

        return ValidationResult.ok();
    }

    public ValidationResult validateUseAbility(GameState state, UseAbility action, Long playerId) {
        PlayerState player = getPlayerState(state, playerId);
        Optional<PokemonInPlay> pokemonOpt = findPokemonInPlay(player, action.pokemonId());
        if (pokemonOpt.isEmpty()) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Pokemon source of ability is not in play.");
        }

        PokemonInPlay pokemon = pokemonOpt.get();
        if (pokemon.isAbilitiesDisabled()) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "This Pokémon's Abilities are disabled.");
        }

        if (state.getTurnFlags().getUsedAbilityPokemonIds() != null
                && state.getTurnFlags().getUsedAbilityPokemonIds().contains(pokemon.getInPlayId())) {
            return ValidationResult.fail(RuleViolation.ALREADY_USED_ABILITY, "This Pokémon has already used its ability this turn.");
        }

        List<AbilityDTO> abilities = pokemon.getBaseCard().getCardDefinition().getAbilities();
        if (abilities == null || action.abilityIndex() < 0 || action.abilityIndex() >= abilities.size()) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Ability index " + action.abilityIndex() + " not found on target Pokemon.");
        }

        CardDTO cardDef = pokemon.getBaseCard().getCardDefinition();
        CardEffectStrategy strategy = cardEffectStrategyResolver.resolve(cardDef);

        if (!strategy.isTurnLimitBypassed()) {
            if (state.getTurnFlags().isHasUsedAbility()) {
                return ValidationResult.fail(RuleViolation.ALREADY_USED_ABILITY, "You have already used an Ability this turn.");
            }
        }

        UUID targetUuid = null;
        UUID sourceUuid = null;
        if (action.targetPokemonId() != null) {
            targetUuid = findPokemonInPlay(player, action.targetPokemonId())
                    .map(PokemonInPlay::getInPlayId)
                    .orElse(null);
            if (targetUuid == null) {
                PlayerState opponent = getOpponentPlayerState(state, playerId);
                targetUuid = findPokemonInPlay(opponent, action.targetPokemonId())
                        .map(PokemonInPlay::getInPlayId)
                        .orElse(null);
            }
            if (targetUuid == null) {
                // Fallback: search in player's hand by cardInstance hashCode
                targetUuid = player.getHand().stream()
                        .filter(c -> c.getInstanceId() != null && (long) c.getInstanceId().hashCode() == action.targetPokemonId())
                        .map(CardInstance::getInstanceId)
                        .findFirst()
                        .orElse(null);
            }
        }
        if (action.sourcePokemonId() != null) {
            sourceUuid = findPokemonInPlay(player, action.sourcePokemonId())
                    .map(PokemonInPlay::getInPlayId)
                    .orElse(null);
        }

        return strategy.validate(state, playerId, cardDef, targetUuid, sourceUuid);
    }

    // --- Helpers ---

    private PlayerState getPlayerState(GameState state, Long playerId) {
        if (Objects.equals(state.getPlayer1State().getUserId(), playerId)) {
            return state.getPlayer1State();
        }
        return state.getPlayer2State();
    }

    private PlayerState getOpponentPlayerState(GameState state, Long playerId) {
        if (Objects.equals(state.getPlayer1State().getUserId(), playerId)) {
            return state.getPlayer2State();
        }
        return state.getPlayer1State();
    }

    private boolean hasAbility(PokemonInPlay pokemon, String abilityName) {
        if (pokemon == null || pokemon.isAbilitiesDisabled() || pokemon.getBaseCard() == null || pokemon.getBaseCard().getCardDefinition() == null) {
            return false;
        }
        List<AbilityDTO> abilities = pokemon.getBaseCard().getCardDefinition().getAbilities();
        if (abilities == null) {
            return false;
        }
        return abilities.stream().anyMatch(a -> abilityName.equalsIgnoreCase(a.getName()));
    }

    private Optional<CardInstance> findCardInHand(PlayerState player, String cardIdStr) {
        if (cardIdStr == null) {
            return Optional.empty();
        }
        try {
            UUID cardId = UUID.fromString(cardIdStr);
            return player.getHand().stream()
                    .filter(c -> Objects.equals(c.getInstanceId(), cardId))
                    .findFirst();
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private Optional<PokemonInPlay> findPokemonInPlay(PlayerState player, Long pokemonId) {
        if (pokemonId == null) {
            return Optional.empty();
        }
        // 1. Check active Pokemon if hash matches
        PokemonInPlay active = player.getActivePokemon();
        if (active != null && active.getInPlayId() != null && (long) active.getInPlayId().hashCode() == pokemonId) {
            return Optional.of(active);
        }
        // 2. Check bench index
        int index = pokemonId.intValue();
        if (index >= 0 && index < player.getBench().size()) {
            return Optional.of(player.getBench().get(index));
        }
        // 3. Check bench hash
        return player.getBench().stream()
                .filter(p -> p.getInPlayId() != null && (long) p.getInPlayId().hashCode() == pokemonId)
                .findFirst();
    }
    private int getActualRetreatCost(GameState state, PokemonInPlay pokemon) {
        Integer baseCost = pokemon.getBaseCard().getCardDefinition().getRetreatCost();
        int cost = baseCost != null ? baseCost : 0;

        if (state.getStadiumCard() != null && "Fairy Garden".equalsIgnoreCase(state.getStadiumCard().getCardDefinition().getName())) {
            boolean hasFairyEnergy = pokemon.getAttachedEnergies().stream()
                    .anyMatch(ci -> ci.getCardDefinition().getEnergyType() == ar.edu.utn.frc.tup.piii.enums.EnergyType.FAIRY);
            if (hasFairyEnergy) {
                cost = Math.max(0, cost - 2);
            }
        }
        return cost;
    }

    private List<ar.edu.utn.frc.tup.piii.enums.EnergyType> getProvidedEnergies(CardInstance ci) {
        if (ci == null || ci.getCardDefinition() == null) {
            return List.of();
        }
        CardDTO def = ci.getCardDefinition();
        if (def.getSupertype() != null && def.getSupertype() != ar.edu.utn.frc.tup.piii.enums.CardSupertype.ENERGY) {
            return List.of();
        }
        if (def.getName() != null && def.getName().equalsIgnoreCase("Double Colorless Energy")) {
            return List.of(ar.edu.utn.frc.tup.piii.enums.EnergyType.COLORLESS, ar.edu.utn.frc.tup.piii.enums.EnergyType.COLORLESS);
        }
        if (def.getName() != null && def.getName().equalsIgnoreCase("Rainbow Energy")) {
            // Represent wildcard energy as a list containing null
            List<ar.edu.utn.frc.tup.piii.enums.EnergyType> wildcards = new ArrayList<>();
            wildcards.add(null);
            return wildcards;
        }
        return def.getEnergyType() != null ? List.of(def.getEnergyType()) : List.of(ar.edu.utn.frc.tup.piii.enums.EnergyType.COLORLESS);
    }

    private ValidationResult validateSetupPlacement(GameState state, SetupPlacement action, Long playerId) {
        if (state.getStatus() != ar.edu.utn.frc.tup.piii.enums.GameStatus.SETUP_PLACEMENT) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Game is not in SETUP_PLACEMENT status.");
        }

        if (!Objects.equals(state.getPlayer1State().getUserId(), playerId) &&
                !Objects.equals(state.getPlayer2State().getUserId(), playerId)) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Player is not in this match.");
        }

        PlayerState player = getPlayerState(state, playerId);

        // A player may only place once
        if (player.getActivePokemon() != null) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "You have already placed your Pokemon.");
        }

        // An Active Pokemon is mandatory
        if (action.activeCardId() == null) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "You must choose an Active Pokemon.");
        }

        Optional<CardInstance> activeCardOpt = findCardInHand(player, action.activeCardId());
        if (activeCardOpt.isEmpty()) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "The chosen Active Pokemon is not in your hand.");
        }
        if (!isBasicPokemon(activeCardOpt.get().getCardDefinition())) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Only a Basic Pokemon can be placed as Active.");
        }

        List<String> benchCardIds = action.benchCardIds() != null ? action.benchCardIds() : List.of();
        if (benchCardIds.size() > 5) {
            return ValidationResult.fail(RuleViolation.BENCH_FULL, "The Bench can hold at most 5 Pokemon.");
        }

        for (String benchId : benchCardIds) {
            if (Objects.equals(benchId, action.activeCardId())) {
                return ValidationResult.fail(RuleViolation.WRONG_PHASE, "A card cannot be both Active and on the Bench.");
            }
            Optional<CardInstance> benchCardOpt = findCardInHand(player, benchId);
            if (benchCardOpt.isEmpty()) {
                return ValidationResult.fail(RuleViolation.WRONG_PHASE, "A chosen Bench Pokemon is not in your hand.");
            }
            if (!isBasicPokemon(benchCardOpt.get().getCardDefinition())) {
                return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Only Basic Pokemon can be placed on the Bench.");
            }
        }

        return ValidationResult.ok();
    }

    private ValidationResult validateSurrender(GameState state, Long playerId) {
        if (state.getStatus() == ar.edu.utn.frc.tup.piii.enums.GameStatus.WAITING
                || state.getStatus() == ar.edu.utn.frc.tup.piii.enums.GameStatus.FINISHED) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "There is no ongoing game to surrender.");
        }

        if (!Objects.equals(state.getPlayer1State().getUserId(), playerId) &&
                !Objects.equals(state.getPlayer2State().getUserId(), playerId)) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Player is not in this match.");
        }

        return ValidationResult.ok();
    }

    private boolean isBasicPokemon(CardDTO card) {
        return card != null
                && card.getSupertype() == CardSupertype.POKEMON
                && card.getSubtypes() != null
                && card.getSubtypes().stream().anyMatch(s -> s.equalsIgnoreCase("Basic"));
    }

    private ValidationResult validateResolveMulligan(GameState state, Long playerId) {
        if (state.getStatus() != ar.edu.utn.frc.tup.piii.enums.GameStatus.MULLIGAN_PENDING) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Game is not in MULLIGAN_PENDING status.");
        }

        // Ensure the player is in this match
        if (!Objects.equals(state.getPlayer1State().getUserId(), playerId) &&
                !Objects.equals(state.getPlayer2State().getUserId(), playerId)) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "Player is not in this match.");
        }

        PlayerState player = getPlayerState(state, playerId);
        if (!mulliganService.needsMulligan(player)) {
            return ValidationResult.fail(RuleViolation.WRONG_PHASE, "You do not need a mulligan.");
        }

        return ValidationResult.ok();
    }
}
