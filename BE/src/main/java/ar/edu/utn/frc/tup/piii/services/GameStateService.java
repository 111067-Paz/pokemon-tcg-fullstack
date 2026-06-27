package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.dtos.game.*;
import ar.edu.utn.frc.tup.piii.services.game.CardInstance;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import org.springframework.stereotype.Service;

import java.util.stream.Collectors;

/**
 * Service to map internal in-memory GameState (which uses Flyweight CardInstance)
 * to API-facing GameStateDTO, PlayerViewDTO, and OpponentViewDTO.
 */
@Service
public class GameStateService {

    public GameStateDTO mapToDTO(GameState state, Long requestPlayerId) {
        boolean isPlayer1 = state.getPlayer1State().getUserId().equals(requestPlayerId);
        PlayerState myState = isPlayer1 ? state.getPlayer1State() : state.getPlayer2State();
        PlayerState opponentState = isPlayer1 ? state.getPlayer2State() : state.getPlayer1State();

        return new GameStateDTO(
            state.getMatchId(),
            state.getStatus(),
            state.getTurnNumber(),
            state.getActivePlayerId(),
            state.getTurnPhase(),
            mapToPlayerView(myState),
            mapToOpponentView(opponentState, state.getStatus()),
            state.isFirstTurnOfGame(),
            state.getCoinFlipResult(),
            state.getTurnFlags(),
            state.getWinnerId(),
            state.getVictoryType()
        );
    }

    private PlayerViewDTO mapToPlayerView(PlayerState ps) {
        return new PlayerViewDTO(
            ps.getUserId(),
            ps.getHand().stream().map(this::mapCard).collect(Collectors.toList()),
            ps.getDeck().size(),
            ps.getPrizeCards().size(),
            ps.getDiscardPile().stream().map(this::mapCard).collect(Collectors.toList()),
            mapPokemon(ps.getActivePokemon()),
            ps.getBench().stream().map(this::mapPokemon).collect(Collectors.toList()),
            ps.getMulliganCount()
        );
    }

    private OpponentViewDTO mapToOpponentView(PlayerState ps, ar.edu.utn.frc.tup.piii.enums.GameStatus status) {
        if (ps == null) {
            return null;
        }
        boolean hideDetails = (status != ar.edu.utn.frc.tup.piii.enums.GameStatus.ACTIVE && status != ar.edu.utn.frc.tup.piii.enums.GameStatus.FINISHED);

        return new OpponentViewDTO(
            ps.getUserId(),
            ps.getHand().size(), // Only size!
            ps.getDeck().size(),
            ps.getPrizeCards().size(),
            ps.getDiscardPile().stream().map(this::mapCard).collect(Collectors.toList()),
            hideDetails ? mapPokemonFaceDown(ps.getActivePokemon()) : mapPokemon(ps.getActivePokemon()),
            ps.getBench().stream()
                .map(p -> hideDetails ? mapPokemonFaceDown(p) : mapPokemon(p))
                .collect(Collectors.toList()),
            ps.getMulliganCount()
        );
    }

    private PokemonInPlayDTO mapPokemonFaceDown(PokemonInPlay p) {
        if (p == null) return null;
        return new PokemonInPlayDTO(
            p.getInPlayId(),
            null, // baseCard is null (face down)
            p.getCurrentHp(),
            p.getDamageCounters(),
            java.util.List.of(), // energies hidden
            null, // tool hidden
            java.util.List.of(),
            p.isActive()
        );
    }

    private PokemonInPlayDTO mapPokemon(PokemonInPlay p) {
        if (p == null) return null;
        return new PokemonInPlayDTO(
            p.getInPlayId(),
            mapCard(p.getBaseCard()),
            p.getCurrentHp(),
            p.getDamageCounters(),
            p.getAttachedEnergies().stream().map(this::mapCard).collect(Collectors.toList()),
            mapCard(p.getAttachedTool()),
            p.getConditions().stream().map(Enum::name).collect(Collectors.toList()),
            p.isActive()
        );
    }

    /**
     * Helper to map our in-memory Flyweight CardInstance to the public CardDTO.
     * Takes the shared intrinsic metadata and overrides the ID with the runtime extrinsic instanceId.
     */
    private CardDTO mapCard(CardInstance ci) {
        if (ci == null) return null;
        CardDTO def = ci.getCardDefinition();
        return CardDTO.builder()
            .id(ci.getInstanceId()) // Use runtime instanceId!
            .apiId(def.getApiId())
            .name(def.getName())
            .supertype(def.getSupertype())
            .subtypes(def.getSubtypes())
            .imageUrlSmall(def.getImageUrlSmall())
            .imageUrlLarge(def.getImageUrlLarge())
            .setCode(def.getSetCode())
            .setName(def.getSetName())
            .hp(def.getHp())
            .stage(def.getStage())
            .pokemonType(def.getPokemonType())
            .evolvesFrom(def.getEvolvesFrom())
            .isEx(def.getIsEx())
            .isMega(def.getIsMega())
            .retreatCost(def.getRetreatCost())
            .weakness(def.getWeakness())
            .weaknessMult(def.getWeaknessMult())
            .resistance(def.getResistance())
            .resistanceValue(def.getResistanceValue())
            .attacks(def.getAttacks())
            .abilities(def.getAbilities())
            .energyType(def.getEnergyType())
            .isBasic(def.getIsBasic())
            .trainerSubtype(def.getTrainerSubtype())
            .effectText(def.getEffectText())
            .build();
    }
}
