package ar.edu.utn.frc.tup.piii.services.game.turn;

import ar.edu.utn.frc.tup.piii.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.enums.TurnPhase;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import ar.edu.utn.frc.tup.piii.services.game.knockout.KnockoutService;
import ar.edu.utn.frc.tup.piii.services.game.status.StatusEffectManager;
import ar.edu.utn.frc.tup.piii.services.game.victory.VictoryConditionChecker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TurnManager {

    private final StatusEffectManager statusEffectManager;
    private final KnockoutService knockoutService;
    private final VictoryConditionChecker victoryConditionChecker;

    /**
     * Returns the concrete TurnPhaseState implementation for the current phase in GameState.
     */
    public TurnPhaseState currentPhaseState(GameState state) {
        if (state.getTurnPhase() == null) {
            return new DrawPhaseState();
        }
        return switch (state.getTurnPhase()) {
            case DRAW -> new DrawPhaseState();
            case MAIN -> new MainPhaseState();
            case ATTACK -> new AttackPhaseState();
            case BETWEEN_TURNS -> new BetweenTurnsPhaseState();
        };
    }

    /**
     * Starts a turn. If it is the first turn of the game, skips the draw phase and moves directly to MAIN.
     */
    public void startTurn(GameState state) {
        state.setTurnPhase(TurnPhase.DRAW);
        if (state.isFirstTurnOfGame()) {
            // First turn of the starting player: skip draw and block attack.
            state.setTurnPhase(TurnPhase.MAIN);
        }
    }

    /**
     * Transitions the game state to the next phase.
     */
    public void advancePhase(GameState state, TurnPhase next) {
        state.setTurnPhase(next);
    }

    /**
     * Ends the active player's turn, switches the active player, increments turn number,
     * resets turn flags, clears the first turn of the game flag, and moves to BETWEEN_TURNS phase.
     */
    public void endTurn(GameState state) {
        state.setTurnPhase(TurnPhase.BETWEEN_TURNS);

        // 1. Process status effects only for the player whose turn is ending
        PlayerState endingPlayerState = state.getPlayer1State().getUserId().equals(state.getActivePlayerId())
                ? state.getPlayer1State()
                : state.getPlayer2State();
        PokemonInPlay endingPlayerActive = endingPlayerState.getActivePokemon();
        if (endingPlayerActive != null) {
            statusEffectManager.processBetweenTurns(endingPlayerActive);
        }

        // 2. Process Knockouts
        knockoutService.checkAndProcessKnockouts(state);

        // Auto-promote fallback ONLY for the player whose turn is ending
        autoPromoteIfNull(endingPlayerState);

        // 3. Check victory conditions
        victoryConditionChecker.check(state).ifPresentOrElse(
                victory -> {
                    state.setStatus(GameStatus.FINISHED);
                    state.setWinnerId(victory.getWinnerId());
                    state.setVictoryType(victory.getVictoryType());
                },
                () -> {
                    // Switch active player
                    Long activePlayerId = state.getActivePlayerId();
                    Long player1Id = state.getPlayer1State().getUserId();
                    Long player2Id = state.getPlayer2State().getUserId();

                    if (player1Id.equals(activePlayerId)) {
                        state.setActivePlayerId(player2Id);
                    } else {
                        state.setActivePlayerId(player1Id);
                    }

                    // Reset temporary status on the new active player's Pokemon
                    PlayerState newActivePlayer = player1Id.equals(state.getActivePlayerId())
                            ? state.getPlayer1State()
                            : state.getPlayer2State();
                    if (newActivePlayer.getActivePokemon() != null) {
                        newActivePlayer.getActivePokemon().setHardenActive(false);
                        newActivePlayer.getActivePokemon().setImmuneToAttacks(false);
                    }

                    // Reset disabled attack index on the player who is leaving the active turn
                    PlayerState oldActivePlayer = player1Id.equals(state.getActivePlayerId())
                            ? state.getPlayer2State()
                            : state.getPlayer1State();
                    oldActivePlayer.setSupporterBlocked(false);
                    if (oldActivePlayer.getActivePokemon() != null) {
                        oldActivePlayer.getActivePokemon().setDisabledAttackIndex(null);
                        oldActivePlayer.getActivePokemon().setRetreatBlocked(false);
                        oldActivePlayer.getActivePokemon().setMoonblastEffectActive(false);
                        oldActivePlayer.getActivePokemon().setMentalPanicActive(false);
                        if (state.getTurnFlags() != null && !state.getTurnFlags().isHasAttacked()) {
                            oldActivePlayer.getActivePokemon().setAttackBlocked(false);
                        }
                    }

                    // Decrement and clear abilities disabled status
                    decrementAbilitiesDisabledCount(state.getPlayer1State(), oldActivePlayer.getUserId());
                    decrementAbilitiesDisabledCount(state.getPlayer2State(), oldActivePlayer.getUserId());

                    // Decrement and clear X Blast disabled status
                    decrementXBlastDisabledCount(state.getPlayer1State(), oldActivePlayer.getUserId());
                    decrementXBlastDisabledCount(state.getPlayer2State(), oldActivePlayer.getUserId());

                    // Decrement and clear King's Shield disabled status
                    decrementKingsShieldCount(state.getPlayer1State(), oldActivePlayer.getUserId());
                    decrementKingsShieldCount(state.getPlayer2State(), oldActivePlayer.getUserId());

                    // Decrement and clear Metal Wallop boost status
                    decrementMetalWallopCount(state.getPlayer1State(), oldActivePlayer.getUserId());
                    decrementMetalWallopCount(state.getPlayer2State(), oldActivePlayer.getUserId());

                    // Increment turn number
                    state.setTurnNumber(state.getTurnNumber() + 1);

                    // Reset turn flags
                    if (state.getTurnFlags() != null) {
                        state.getTurnFlags().reset();
                    }

                    // The first turn of the game is now over
                    state.setFirstTurnOfGame(false);

                    // Transition to DRAW
                    state.setTurnPhase(TurnPhase.DRAW);

                    // Check if new active player has deck out on start of their turn
                    victoryConditionChecker.check(state).ifPresent(victory -> {
                        state.setStatus(GameStatus.FINISHED);
                        state.setWinnerId(victory.getWinnerId());
                        state.setVictoryType(victory.getVictoryType());
                    });
                }
        );
    }

    private void autoPromoteIfNull(PlayerState player) {
        if (player != null && player.getActivePokemon() == null && player.getBench() != null && !player.getBench().isEmpty()) {
            PokemonInPlay replacement = player.getBench().remove(0);
            replacement.setActive(true);
            player.setActivePokemon(replacement);
        }
    }

    private void decrementAbilitiesDisabledCount(PlayerState player, Long sourcePlayerId) {
        if (player == null) return;
        PokemonInPlay active = player.getActivePokemon();
        if (active != null) {
            decrementPokemonAbilitiesDisabled(active, sourcePlayerId);
        }
        if (player.getBench() != null) {
            for (PokemonInPlay benchPk : player.getBench()) {
                decrementPokemonAbilitiesDisabled(benchPk, sourcePlayerId);
            }
        }
    }

    private void decrementPokemonAbilitiesDisabled(PokemonInPlay pokemon, Long sourcePlayerId) {
        if (pokemon.getAbilitiesDisabledTurnCount() != null && pokemon.getAbilitiesDisabledTurnCount() > 0) {
            if (sourcePlayerId.equals(pokemon.getAbilitiesDisabledSourcePlayerId())) {
                int newCount = pokemon.getAbilitiesDisabledTurnCount() - 1;
                pokemon.setAbilitiesDisabledTurnCount(newCount);
                if (newCount <= 0) {
                    pokemon.setAbilitiesDisabledSourcePlayerId(null);
                }
            }
        }
    }

    private void decrementXBlastDisabledCount(PlayerState player, Long oldActivePlayerId) {
        if (player == null || !player.getUserId().equals(oldActivePlayerId)) {
            return;
        }
        if (player.getActivePokemon() != null && player.getActivePokemon().getXBlastDisabledTurnsLeft() != null) {
            int left = player.getActivePokemon().getXBlastDisabledTurnsLeft() - 1;
            if (left <= 0) {
                player.getActivePokemon().setXBlastDisabledTurnsLeft(null);
            } else {
                player.getActivePokemon().setXBlastDisabledTurnsLeft(left);
            }
        }
    }

    private void decrementKingsShieldCount(PlayerState player, Long oldActivePlayerId) {
        if (player == null || !player.getUserId().equals(oldActivePlayerId)) {
            return;
        }
        if (player.getActivePokemon() != null && player.getActivePokemon().getKingsShieldDisabledTurnsLeft() != null) {
            int left = player.getActivePokemon().getKingsShieldDisabledTurnsLeft() - 1;
            if (left <= 0) {
                player.getActivePokemon().setKingsShieldDisabledTurnsLeft(null);
            } else {
                player.getActivePokemon().setKingsShieldDisabledTurnsLeft(left);
            }
        }
    }

    private void decrementMetalWallopCount(PlayerState player, Long oldActivePlayerId) {
        if (player == null || !player.getUserId().equals(oldActivePlayerId)) {
            return;
        }
        if (player.getActivePokemon() != null && player.getActivePokemon().getMetalWallopTurnsLeft() != null) {
            int left = player.getActivePokemon().getMetalWallopTurnsLeft() - 1;
            if (left <= 0) {
                player.getActivePokemon().setMetalWallopTurnsLeft(null);
            } else {
                player.getActivePokemon().setMetalWallopTurnsLeft(left);
            }
        }
    }
}
