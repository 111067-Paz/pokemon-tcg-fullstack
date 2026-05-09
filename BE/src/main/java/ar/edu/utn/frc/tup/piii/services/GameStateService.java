package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.game.*;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.PlayerState;
import ar.edu.utn.frc.tup.piii.services.game.PokemonInPlay;
import org.springframework.stereotype.Service;

import java.util.stream.Collectors;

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
            mapToOpponentView(opponentState),
            state.isFirstTurnOfGame()
        );
    }

    private PlayerViewDTO mapToPlayerView(PlayerState ps) {
        return new PlayerViewDTO(
            ps.getUserId(),
            ps.getHand(),
            ps.getDeck().size(),
            ps.getPrizeCards().size(),
            ps.getDiscardPile(),
            mapPokemon(ps.getActivePokemon()),
            ps.getBench().stream().map(this::mapPokemon).collect(Collectors.toList()),
            ps.getMulliganCount()
        );
    }

    private OpponentViewDTO mapToOpponentView(PlayerState ps) {
        return new OpponentViewDTO(
            ps.getUserId(),
            ps.getHand().size(), // Only size!
            ps.getDeck().size(),
            ps.getPrizeCards().size(),
            ps.getDiscardPile(),
            mapPokemon(ps.getActivePokemon()),
            ps.getBench().stream().map(this::mapPokemon).collect(Collectors.toList()),
            ps.getMulliganCount()
        );
    }

    private PokemonInPlayDTO mapPokemon(PokemonInPlay p) {
        if (p == null) return null;
        return new PokemonInPlayDTO(
            p.getInPlayId(),
            p.getBaseCard(),
            p.getCurrentHp(),
            p.getDamageCounters(),
            p.getAttachedEnergies(),
            p.getAttachedTool(),
            p.getConditions().stream().map(Enum::name).collect(Collectors.toList()),
            p.isActive()
        );
    }
}
