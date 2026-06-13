package ar.edu.utn.frc.tup.piii.services.game.action;

import ar.edu.utn.frc.tup.piii.dtos.card.AttackDTO;
import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.dtos.game.action.*;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.TrainerSubtype;
import ar.edu.utn.frc.tup.piii.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.services.game.*;
import ar.edu.utn.frc.tup.piii.services.game.action.effect.CardEffectStrategyResolver;
import ar.edu.utn.frc.tup.piii.services.game.attack.chain.AttackChainBuilder;
import ar.edu.utn.frc.tup.piii.services.game.engine.context.AttackContext;
import ar.edu.utn.frc.tup.piii.services.game.event.GameEvent;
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

    /**
     * Executes the gameplay action, mutates the state in memory, and returns the generated events.
     */
    public List<GameEvent> dispatch(GameState state, Long playerId, GameAction action) {
        List<GameEvent> events = new ArrayList<>();
        PlayerState player = getPlayerState(state, playerId);

        switch (action) {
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
                    CardInstance evolutionInstance = handCard.get();
                    PokemonInPlay target = targetOpt.get();

                    player.getHand().remove(evolutionInstance);
                    target.setBaseCard(evolutionInstance);
                    target.getConditions().clear();

                    int maxHp = evolutionInstance.getCardDefinition().getHp();
                    target.setCurrentHp(Math.max(0, maxHp - (target.getDamageCounters() * 10)));
                    target.setTurnEnteredPlay(state.getTurnNumber());

                    events.add(new GameEvent("EVOLVE_POKEMON", "Evolved " + evolutionInstance.getCardDefinition().getEvolvesFrom() + " into " + evolutionInstance.getCardDefinition().getName(), playerId));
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

                    events.add(new GameEvent("ATTACH_ENERGY", "Attached Energy " + energyInstance.getCardDefinition().getName() + " to " + target.getBaseCard().getCardDefinition().getName(), playerId));
                }
            }
            case Retreat retreat -> {
                PokemonInPlay active = player.getActivePokemon();
                Optional<PokemonInPlay> replacementOpt = findPokemonInPlay(player, retreat.replacementPokemonId());

                if (active != null && replacementOpt.isPresent()) {
                    PokemonInPlay replacement = replacementOpt.get();

                    // Discard retreat cost energies automatically
                    Integer retreatCost = active.getBaseCard().getCardDefinition().getRetreatCost();
                    int cost = retreatCost != null ? retreatCost : 0;
                    if (cost > 0 && active.getAttachedEnergies() != null) {
                        List<CardInstance> discarded = active.getAttachedEnergies().stream()
                                .limit(cost)
                                .collect(Collectors.toList());

                        active.getAttachedEnergies().removeAll(discarded);
                        player.getDiscardPile().addAll(discarded);
                    }

                    // Remove conditions on retreat
                    active.getConditions().clear();

                    // Switch active and bench positions
                    active.setActive(false);
                    player.getBench().remove(replacement);
                    player.getBench().add(active);

                    replacement.setActive(true);
                    player.setActivePokemon(replacement);

                    state.getTurnFlags().setHasRetreated(true);
                    events.add(new GameEvent("RETREAT_POKEMON", "Retreated Active Pokemon to Bench and promoted " + replacement.getBaseCard().getCardDefinition().getName(), playerId));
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

                    // Execute strategy
                    cardEffectStrategyResolver.resolve(instance.getCardDefinition())
                            .execute(state, playerId, instance.getCardDefinition(), null);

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
                        AttackContext ctx = new AttackContext(state, playerId, attack.getName(), attack.getBaseDamage());

                        // Process the CoR Chain
                        attackChainBuilder.buildChain().process(ctx);

                        events.add(new GameEvent("ATTACK_RESOLVED", "Active Pokemon attacked using: " + attack.getName() + " dealing " + ctx.getCalculatedDamage() + " damage", playerId));
                    }
                }
            }
            case EndTurn ignored -> {
                turnManager.endTurn(state);
                events.add(new GameEvent("TURN_ENDED", "Player ended their turn.", playerId));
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

    // Legacy support for backwards compatibility
    public void dispatch(GameState state, Long playerId, CardDTO card, UUID targetId) {
        cardEffectStrategyResolver.resolve(card).execute(state, playerId, card, targetId);
    }
}
