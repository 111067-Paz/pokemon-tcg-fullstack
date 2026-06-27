package ar.edu.utn.frc.tup.piii.services.game.action;

import ar.edu.utn.frc.tup.piii.dtos.card.AbilityDTO;
import ar.edu.utn.frc.tup.piii.dtos.card.AttackDTO;
import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.dtos.game.action.*;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.enums.TrainerSubtype;
import ar.edu.utn.frc.tup.piii.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.services.game.*;
import ar.edu.utn.frc.tup.piii.services.game.action.effect.CardEffectStrategy;
import ar.edu.utn.frc.tup.piii.services.game.action.effect.CardEffectStrategyResolver;
import ar.edu.utn.frc.tup.piii.services.game.attack.chain.AttackChainBuilder;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
import ar.edu.utn.frc.tup.piii.services.game.setup.GameSetupService;
import ar.edu.utn.frc.tup.piii.services.game.setup.MulliganService;
import ar.edu.utn.frc.tup.piii.services.game.turn.TurnManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class GameActionDispatcher {

    private final CardEffectStrategyResolver cardEffectStrategyResolver;
    private final TurnManager turnManager;
    private final AttackChainBuilder attackChainBuilder;
    private final GameSetupService gameSetupService;
    private final MulliganService mulliganService;

    /**
     * Executes the gameplay action, mutates the state in memory, and returns the generated events.
     */
    public List<GameEvent> dispatch(GameState state, Long playerId, GameAction action) {
        List<GameEvent> events = new ArrayList<>();
        PlayerState player = getPlayerState(state, playerId);

        switch (action) {
            case ResolveMulligan resolve -> {
                PlayerState opponent = state.getPlayer1State().getUserId().equals(playerId)
                        ? state.getPlayer2State()
                        : state.getPlayer1State();

                mulliganService.applyMulligan(player, opponent);
                events.add(new GameEvent("MULLIGAN", "Player took a Mulligan. Opponent will draw an extra card once setup is finalized.", playerId));

                if (!mulliganService.needsMulligan(state.getPlayer1State()) && !mulliganService.needsMulligan(state.getPlayer2State())) {
                    state.setStatus(GameStatus.SETUP_PLACEMENT);
                    events.add(new GameEvent("SETUP_PLACEMENT_PENDING", "Mulligans resolved. Each player must choose their Active and Bench Pokemon.", playerId));
                } else {
                    state.setStatus(GameStatus.MULLIGAN_PENDING);
                }
            }
            case SetupPlacement placement -> {
                gameSetupService.applyPlacement(state, playerId, placement.activeCardId(), placement.benchCardIds());
                events.add(new GameEvent("SETUP_PLACEMENT", "Player placed their Active and Bench Pokemon.", playerId));
                if (state.getStatus() == GameStatus.ACTIVE) {
                    events.add(new GameEvent("GAME_SETUP_FINALIZED", "Setup finalized. Both players are ready. The battle begins!", playerId));
                }
            }
            case DrawCard draw -> {
                CardInstance card = player.getDeck().pollFirst();
                if (card != null) {
                    player.getHand().add(card);
                    state.getTurnFlags().setHasDrawn(true);
                    events.add(new GameEvent("DRAW_CARD", "Player drew a card: " + card.getCardDefinition().getName(), playerId));
                    
                    // Transition automatically from DRAW to MAIN after drawing
                    if (state.getTurnPhase() == TurnPhase.DRAW) {
                        turnManager.advancePhase(state, TurnPhase.MAIN);
                        events.add(new GameEvent("PHASE_CHANGED", "Phase changed to " + TurnPhase.MAIN, playerId));
                    }
                }
            }
            case PlayBasicPokemon play -> {
                Optional<CardInstance> handCard = findCardInHand(player, play.cardId());
                if (handCard.isPresent()) {
                    CardInstance instance = handCard.get();
                    player.getHand().remove(instance);

                    PokemonInPlay pip = new PokemonInPlay();
                    pip.setInPlayId(UUID.randomUUID());
                    pip.setBaseCard(instance);
                    pip.setCurrentHp(instance.getCardDefinition().getHp());
                    pip.setDamageCounters(0);
                    pip.setAttachedEnergies(new ArrayList<>());
                    pip.setConditions(new java.util.HashSet<>());
                    pip.setTurnEnteredPlay(state.getTurnNumber());
                    pip.setActive(false);

                    player.getBench().add(pip);
                    events.add(new GameEvent("PLAY_BASIC_POKEMON", "Player placed Basic Pokemon on Bench: " + pip.getBaseCard().getCardDefinition().getName(), playerId));
                }
            }
            case EvolvePokemon evolve -> {
                Optional<CardInstance> handCard = findCardInHand(player, evolve.cardId());
                Optional<PokemonInPlay> targetOpt = findPokemonInPlay(player, evolve.targetPokemonId());
                if (handCard.isPresent() && targetOpt.isPresent()) {
                    CardInstance evolutionCard = handCard.get();
                    PokemonInPlay target = targetOpt.get();

                    player.getHand().remove(evolutionCard);

                    if (target.getPreEvolutions() == null) {
                        target.setPreEvolutions(new ArrayList<>());
                    }
                    target.getPreEvolutions().add(target.getBaseCard());

                    target.setBaseCard(evolutionCard);
                    target.getConditions().clear();
                    target.setHardenActive(false);
                    target.setImmuneToAttacks(false);
                    target.setMentalPanicActive(false);
                    target.setAttackBlocked(false);
                    target.setRetreatBlocked(false);
                    target.setMoonblastEffectActive(false);
                    target.setDisabledAttackIndex(null);

                    int maxHp = evolutionCard.getCardDefinition().getHp();
                    target.setCurrentHp(Math.max(0, maxHp - (target.getDamageCounters() * 10)));
                    target.setTurnEnteredPlay(state.getTurnNumber());

                    events.add(new GameEvent("EVOLVE_POKEMON", "Evolved " + target.getPreEvolutions().get(target.getPreEvolutions().size() - 1).getCardDefinition().getName() + " to " + target.getBaseCard().getCardDefinition().getName(), playerId));
                }
            }
            case AttachEnergy attach -> {
                Optional<CardInstance> handCard = findCardInHand(player, attach.energyCardId());
                Optional<PokemonInPlay> targetOpt = findPokemonInPlay(player, attach.targetPokemonId());
                if (handCard.isPresent() && targetOpt.isPresent()) {
                    CardInstance energyInstance = handCard.get();
                    PokemonInPlay target = targetOpt.get();

                    player.getHand().remove(energyInstance);
                    target.getAttachedEnergies().add(energyInstance);
                    state.getTurnFlags().setHasAttachedEnergy(true);

                    if (energyInstance.getCardDefinition().getName() != null && energyInstance.getCardDefinition().getName().equalsIgnoreCase("Rainbow Energy")) {
                        target.takeDamage(1);
                        events.add(new GameEvent("DAMAGE_APPLIED", "Rainbow Energy placed 1 damage counter on " + target.getBaseCard().getCardDefinition().getName(), playerId));
                    }

                    events.add(new GameEvent("ATTACH_ENERGY", "Attached Energy " + energyInstance.getCardDefinition().getName() + " to " + target.getBaseCard().getCardDefinition().getName(), playerId));
                }
            }
            case Retreat retreat -> {
                PokemonInPlay active = player.getActivePokemon();
                Optional<PokemonInPlay> replacementOpt = findPokemonInPlay(player, retreat.replacementPokemonId());

                if (replacementOpt.isPresent()) {
                    PokemonInPlay replacement = replacementOpt.get();

                    if (active != null) {
                        // Discard retreat cost energies automatically
                        int cost = getActualRetreatCost(state, active);
                        if (cost > 0 && active.getAttachedEnergies() != null) {
                            List<CardInstance> discarded = new ArrayList<>();
                            int satisfied = 0;
                            for (CardInstance ci : active.getAttachedEnergies()) {
                                discarded.add(ci);
                                CardDTO def = ci.getCardDefinition();
                                if (def.getName() != null && def.getName().equalsIgnoreCase("Double Colorless Energy")) {
                                    satisfied += 2;
                                } else {
                                    satisfied += 1;
                                }
                                if (satisfied >= cost) {
                                    break;
                                }
                            }

                            active.getAttachedEnergies().removeAll(discarded);
                            player.getDiscardPile().addAll(discarded);
                        }

                        // Remove conditions and temporary status on retreat
                        active.getConditions().clear();
                        active.setHardenActive(false);
                        active.setImmuneToAttacks(false);
                        active.setMentalPanicActive(false);
                        active.setAttackBlocked(false);
                        active.setRetreatBlocked(false);
                        active.setMoonblastEffectActive(false);
                        active.setDisabledAttackIndex(null);

                        // Switch active and bench positions
                        active.setActive(false);
                        player.getBench().remove(replacement);
                        player.getBench().add(active);

                        replacement.setActive(true);
                        player.setActivePokemon(replacement);

                        state.getTurnFlags().setHasRetreated(true);
                        events.add(new GameEvent("RETREAT_POKEMON", "Retreated Active Pokemon to Bench and promoted " + replacement.getBaseCard().getCardDefinition().getName(), playerId));
                    } else {
                        // Free promotion because active is null (after knockout)
                        player.getBench().remove(replacement);
                        replacement.setActive(true);
                        player.setActivePokemon(replacement);

                        events.add(new GameEvent("RETREAT_POKEMON", "Promoted " + replacement.getBaseCard().getCardDefinition().getName() + " to Active slot", playerId));
                    }
                }
            }
            case PlayItem play -> {
                Optional<CardInstance> handCard = findCardInHand(player, play.cardId());
                if (handCard.isPresent()) {
                    CardInstance instance = handCard.get();
                    player.getHand().remove(instance);
                    
                    // Resolve target Long ID to UUID for strategy consumption
                    UUID targetUuid = findPokemonInPlay(player, play.targetPokemonId())
                            .map(PokemonInPlay::getInPlayId)
                            .orElse(null);

                    if (targetUuid == null && play.targetPokemonId() != null) {
                        targetUuid = player.getDiscardPile().stream()
                                .filter(c -> c.getInstanceId() != null && (long) c.getInstanceId().hashCode() == play.targetPokemonId())
                                .map(CardInstance::getInstanceId)
                                .findFirst()
                                .orElse(null);
                    }

                    // Execute strategy
                    cardEffectStrategyResolver.resolve(instance.getCardDefinition())
                            .execute(state, playerId, instance.getCardDefinition(), targetUuid);

                    player.getDiscardPile().add(instance);
                    events.add(new GameEvent("PLAY_ITEM", "Played Item card: " + instance.getCardDefinition().getName(), playerId));
                }
            }
            case PlaySupporter play -> {
                Optional<CardInstance> handCard = findCardInHand(player, play.cardId());
                if (handCard.isPresent()) {
                    CardInstance instance = handCard.get();
                    player.getHand().remove(instance);

                    // Resolve target Long ID to UUID for strategy consumption
                    UUID targetUuid = findPokemonInPlay(player, play.targetPokemonId())
                            .map(PokemonInPlay::getInPlayId)
                            .orElse(null);

                    // Also search opponent's pokemon in play (in case of Team Flare Grunt)
                    if (targetUuid == null && play.targetPokemonId() != null) {
                        PlayerState opponent = state.getPlayer1State().getUserId().equals(playerId)
                                ? state.getPlayer2State()
                                : state.getPlayer1State();
                        targetUuid = findPokemonInPlay(opponent, play.targetPokemonId())
                                .map(PokemonInPlay::getInPlayId)
                                .orElse(null);
                    }

                    // Execute strategy
                    cardEffectStrategyResolver.resolve(instance.getCardDefinition())
                            .execute(state, playerId, instance.getCardDefinition(), targetUuid);

                    state.getTurnFlags().setHasPlayedSupporter(true);
                    player.getDiscardPile().add(instance);
                    events.add(new GameEvent("PLAY_SUPPORTER", "Played Supporter card: " + instance.getCardDefinition().getName(), playerId));
                }
            }
            case PlayStadium play -> {
                Optional<CardInstance> handCard = findCardInHand(player, play.cardId());
                if (handCard.isPresent()) {
                    CardInstance instance = handCard.get();
                    player.getHand().remove(instance);

                    // Place in board stadium slot
                    state.setStadiumCard(instance);
                    state.getTurnFlags().setHasPlayedStadium(true);

                    events.add(new GameEvent("PLAY_STADIUM", "Played Stadium card: " + instance.getCardDefinition().getName(), playerId));
                }
            }
            case AttachTool attach -> {
                Optional<CardInstance> handCard = findCardInHand(player, attach.cardId());
                Optional<PokemonInPlay> targetOpt = findPokemonInPlay(player, attach.targetPokemonId());
                if (handCard.isPresent() && targetOpt.isPresent()) {
                    CardInstance toolInstance = handCard.get();
                    PokemonInPlay target = targetOpt.get();

                    player.getHand().remove(toolInstance);
                    target.setAttachedTool(toolInstance);

                    events.add(new GameEvent("ATTACH_TOOL", "Attached Pokemon Tool " + toolInstance.getCardDefinition().getName() + " to " + target.getBaseCard().getCardDefinition().getName(), playerId));
                }
            }
            case DeclareAttack declare -> {
                PokemonInPlay active = player.getActivePokemon();
                if (active != null && active.getBaseCard().getCardDefinition().getAttacks() != null) {
                    int index = declare.attackIndex();
                    List<AttackDTO> attacks = active.getBaseCard().getCardDefinition().getAttacks();
                    if (index >= 0 && index < attacks.size()) {
                        AttackDTO attack = attacks.get(index);
                        AttackContext ctx = new AttackContext(state, playerId, attack.getName(), attack.getBaseDamage(), attack.getEffectText());
                        ctx.setTargetPokemonId(declare.targetPokemonId());
                        ctx.setChosenAttackIndex(declare.chosenAttackIndex());
                        ctx.setChooseOption(declare.chooseOption());
                        ctx.setTargetPokemonIds(declare.targetPokemonIds());

                        // Process the CoR Chain
                        if (state.getTurnFlags() != null) {
                            state.getTurnFlags().setHasAttacked(true);
                        }
                        attackChainBuilder.buildChain().process(ctx);
                        events.addAll(ctx.getEvents());

                        if (ctx.isAttackFailed()) {
                            // ConfusionCheckHandler stops the chain before reaching EndTurnHandler,
                            // so the turn must be ended explicitly here (unless the game already finished).
                            if (state.getStatus() != GameStatus.FINISHED) {
                                turnManager.endTurn(state);
                            }
                            events.add(new GameEvent("ATTACK_FAILED", "Attack failed: " + attack.getName() + " could not be executed.", playerId));
                        } else {
                            events.add(new GameEvent("ATTACK_RESOLVED", "Active Pokemon attacked using: " + attack.getName() + " dealing " + ctx.getCalculatedDamage() + " damage", playerId));
                        }
                    }
                }
            }
            case UseAbility useAbility -> {
                Optional<PokemonInPlay> sourceOpt = findPokemonInPlay(player, useAbility.pokemonId());
                if (sourceOpt.isPresent()) {
                    PokemonInPlay source = sourceOpt.get();
                    List<AbilityDTO> abilities = source.getBaseCard().getCardDefinition().getAbilities();
                    int abilityIndex = useAbility.abilityIndex();
                    if (abilities != null && abilityIndex >= 0 && abilityIndex < abilities.size()) {
                        AbilityDTO ability = abilities.get(abilityIndex);
                        CardDTO sourceCard = source.getBaseCard().getCardDefinition();
                        int handSizeBefore = player.getHand().size();
                        UUID targetUuid = null;
                        UUID sourceUuid = null;
                        if (useAbility.targetPokemonId() != null) {
                            targetUuid = findPokemonInPlay(player, useAbility.targetPokemonId())
                                    .map(PokemonInPlay::getInPlayId)
                                    .orElse(null);
                            if (targetUuid == null) {
                                PlayerState opponent = state.getPlayer1State().getUserId().equals(playerId)
                                        ? state.getPlayer2State()
                                        : state.getPlayer1State();
                                targetUuid = findPokemonInPlay(opponent, useAbility.targetPokemonId())
                                        .map(PokemonInPlay::getInPlayId)
                                        .orElse(null);
                            }
                            if (targetUuid == null) {
                                // Fallback: search in player's hand by cardInstance hashCode
                                targetUuid = player.getHand().stream()
                                        .filter(c -> c.getInstanceId() != null && (long) c.getInstanceId().hashCode() == useAbility.targetPokemonId())
                                        .map(CardInstance::getInstanceId)
                                        .findFirst()
                                        .orElse(null);
                            }
                        }
                        if (useAbility.sourcePokemonId() != null) {
                            sourceUuid = findPokemonInPlay(player, useAbility.sourcePokemonId())
                                    .map(PokemonInPlay::getInPlayId)
                                    .orElse(null);
                        }

                        CardEffectStrategy strategy;
                        try {
                            strategy = cardEffectStrategyResolver.resolve(sourceCard);
                        } catch (IllegalArgumentException e) {
                            events.add(new GameEvent("ABILITY_FAILED", "Ability " + ability.getName() + " is not yet implemented.", playerId));
                            break;
                        }

                        strategy.execute(state, playerId, sourceCard, targetUuid, sourceUuid);

                        if (!"Fairy Transfer".equalsIgnoreCase(ability.getName())) {
                            state.getTurnFlags().setHasUsedAbility(true);
                        }

                        String baseMessage = "Used ability: " + ability.getName() + " from " + sourceCard.getName();
                        if (player.getHand().size() == handSizeBefore && handSizeBefore >= 6) {
                            events.add(new GameEvent("ABILITY_USED", baseMessage + " - you already have 6 or more cards in hand, no cards were drawn.", playerId));
                        } else {
                            events.add(new GameEvent("ABILITY_USED", baseMessage, playerId));
                        }
                    }
                }
            }
            case EndTurn ignored -> {
                turnManager.endTurn(state);
                events.add(new GameEvent("TURN_ENDED", "Player ended their turn.", playerId));
            }
            case Surrender ignored -> {
                PlayerState opponent = state.getPlayer1State().getUserId().equals(playerId)
                        ? state.getPlayer2State()
                        : state.getPlayer1State();

                state.setStatus(GameStatus.FINISHED);
                state.setWinnerId(opponent.getUserId());
                state.setVictoryType(ar.edu.utn.frc.tup.piii.enums.VictoryType.SURRENDER);
                events.add(new GameEvent("GAME_END", "Player surrendered. Winner ID: " + opponent.getUserId() + " via SURRENDER", opponent.getUserId()));
            }
            default -> {}
        }

        return events;
    }

    // --- Helpers ---

    private PlayerState getPlayerState(GameState state, Long playerId) {
        if (Objects.equals(state.getPlayer1State().getUserId(), playerId)) {
            return state.getPlayer1State();
        }
        return state.getPlayer2State();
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

    // Legacy support for backwards compatibility
    public void dispatch(GameState state, Long playerId, CardDTO card, UUID targetId) {
        cardEffectStrategyResolver.resolve(card).execute(state, playerId, card, targetId);
    }
}
