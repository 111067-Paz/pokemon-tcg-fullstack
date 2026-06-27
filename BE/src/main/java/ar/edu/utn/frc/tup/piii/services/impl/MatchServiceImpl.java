package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.CreateMatchRequest;
import ar.edu.utn.frc.tup.piii.dtos.JoinMatchRequest;
import ar.edu.utn.frc.tup.piii.dtos.LobbyMatchDTO;
import ar.edu.utn.frc.tup.piii.dtos.MatchDTO;
import ar.edu.utn.frc.tup.piii.dtos.response.MatchHistoryEntryDTO;
import ar.edu.utn.frc.tup.piii.entities.Deck;
import ar.edu.utn.frc.tup.piii.entities.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.User;
import ar.edu.utn.frc.tup.piii.enums.MatchStatus;
import ar.edu.utn.frc.tup.piii.exceptions.*;
import ar.edu.utn.frc.tup.piii.repositories.MatchRepository;
import ar.edu.utn.frc.tup.piii.services.DeckService;
import ar.edu.utn.frc.tup.piii.services.MatchService;
import ar.edu.utn.frc.tup.piii.services.UserService;
import ar.edu.utn.frc.tup.piii.mappers.MatchMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Implementation of {@link MatchService}.
 *
 * <p>Handles all match-related business logic including creating matches,
 * joining matches, and retrieving match information.</p>
 */
@Service
public class MatchServiceImpl implements MatchService {

    private final MatchRepository matchRepository;
    private final MatchMapper matchMapper;
    private final UserService userService;
    private final DeckService deckService;
    private final SimpMessagingTemplate messagingTemplate;

    public MatchServiceImpl(MatchRepository matchRepository, MatchMapper matchMapper,
                            UserService userService, DeckService deckService,
                            SimpMessagingTemplate messagingTemplate) {
        this.matchRepository = matchRepository;
        this.matchMapper = matchMapper;
        this.userService = userService;
        this.deckService = deckService;
        this.messagingTemplate = messagingTemplate;
    }

    @Override
    public MatchDTO createMatch(Long userId, CreateMatchRequest request) {
        User player = userService.getEntityById(userId);
        Deck deck = deckService.getEntityById(request.deckId());
        verifyDeckOwnership(deck, player.getId());
        verifyDeckIsValid(deck);

        MatchEntity matchEntity = new MatchEntity();
        matchEntity.setStatus(MatchStatus.WAITING);
        matchEntity.setPlayer1(player);
        matchEntity.setPlayer2(null);
        matchEntity.setDeck1(deck);
        matchEntity.setDeck2(null);
        matchEntity.setName(request.name() != null && !request.name().isBlank()
                ? request.name()
                : "Match of " + player.getUsername());

        MatchEntity savedEntity = matchRepository.save(matchEntity);
        return matchMapper.toDTO(savedEntity);
    }

    @Override
    public MatchDTO joinMatch(Long matchId, Long userId, JoinMatchRequest request) {
        MatchEntity matchEntity = matchRepository.findById(matchId)
                .orElseThrow(() -> new MatchNotFoundException(matchId));

        if (matchEntity.getPlayer1() != null && Objects.equals(matchEntity.getPlayer1().getId(), userId)) {
            throw new PlayerAlreadyInMatchException(userId, matchId);
        }

        if (matchEntity.getStatus() != MatchStatus.WAITING) {
            throw new MatchNotJoinableException(matchId);
        }

        if (matchEntity.getPlayer2() != null) {
            throw new MatchAlreadyFullException(matchId);
        }

        User player = userService.getEntityById(userId);
        Deck deck = deckService.getEntityById(request.deckId());
        verifyDeckOwnership(deck, player.getId());
        verifyDeckIsValid(deck);

        matchEntity.setPlayer2(player);
        matchEntity.setDeck2(deck);
        // Transition to SETUP: both players are in the match, waiting for both to signal ready
        matchEntity.setStatus(MatchStatus.SETUP);

        MatchEntity savedEntity = matchRepository.save(matchEntity);

        // Broadcast PLAYER_JOINED so Player 1's lobby updates in real time (no polling delay)
        java.util.Map<String, Object> joinedEventMap = new java.util.LinkedHashMap<>();
        joinedEventMap.put("type", "PLAYER_JOINED");
        joinedEventMap.put("matchId", matchId);
        joinedEventMap.put("player2Id", userId);
        joinedEventMap.put("player2Username", player.getUsername());
        joinedEventMap.put("status", MatchStatus.SETUP.name());
        Object joinedEvent = joinedEventMap;
        messagingTemplate.convertAndSend("/topic/matches/" + matchId, joinedEvent);

        return matchMapper.toDTO(savedEntity);
    }

    @Override
    public MatchDTO getMatch(Long matchId) {
        MatchEntity matchEntity = matchRepository.findById(matchId)
                .orElseThrow(() -> new MatchNotFoundException(matchId));
        return matchMapper.toDTO(matchEntity);
    }

    @Override
    public List<LobbyMatchDTO> getAvailableMatches() {
        java.time.LocalDateTime cutoff = java.time.LocalDateTime.now().minusHours(1);
        return matchRepository.findAvailableMatches(cutoff).stream()
                .map(matchMapper::toLobbyDTO)
                .collect(Collectors.toList());
    }

    @Override
    public void deleteMatch(Long matchId, Long userId) {
        MatchEntity matchEntity = matchRepository.findById(matchId)
                .orElseThrow(() -> new MatchNotFoundException(matchId));

        if (!Objects.equals(matchEntity.getPlayer1().getId(), userId)) {
            throw new DeckAccessDeniedException(matchId);
        }

        if (matchEntity.getPlayer2() != null) {
            throw new MatchNotJoinableException(matchId);
        }

        matchRepository.delete(matchEntity);
    }

    @Override
    public List<MatchHistoryEntryDTO> getMatchHistory(Long userId) {
        return matchRepository.findFinishedMatchesForUser(userId).stream()
                .map(match -> toHistoryEntry(match, userId))
                .collect(Collectors.toList());
    }

    @Override
    public List<MatchDTO> getCurrentMatches(Long userId) {
        return matchRepository.findCurrentMatchesForUser(userId).stream()
                .map(matchMapper::toDTO)
                .collect(Collectors.toList());
    }


    // Resolves WON/LOST/DRAW relative to the requesting user — never assumes
    // "the opponent" or "the winner" without checking which side userId is on,
    // since the same match reads as a win for one player and a loss for the
    // other (see the equivalent perspective bug fixed on the FE result modal).
    private MatchHistoryEntryDTO toHistoryEntry(MatchEntity match, Long userId) {
        User opponent = Objects.equals(match.getPlayer1().getId(), userId) ? match.getPlayer2() : match.getPlayer1();

        MatchHistoryEntryDTO.MatchResult result;
        if (match.getWinner() == null) {
            result = MatchHistoryEntryDTO.MatchResult.DRAW;
        } else if (Objects.equals(match.getWinner().getId(), userId)) {
            result = MatchHistoryEntryDTO.MatchResult.WON;
        } else {
            result = MatchHistoryEntryDTO.MatchResult.LOST;
        }

        return MatchHistoryEntryDTO.builder()
                .matchId(match.getId())
                .opponentUsername(opponent.getUsername())
                .result(result)
                .victoryType(match.getVictoryType())
                .finishedAt(match.getUpdatedAt())
                .build();
    }

    private void verifyDeckOwnership(Deck deck, Long userId) {
        User owner = deck.getOwner();
        if (owner == null || !Objects.equals(owner.getId(), userId)) {
            throw new DeckAccessDeniedException(deck.getId());
        }
    }

    private void verifyDeckIsValid(Deck deck) {
        if (!deck.isValid()) {
            throw new DeckValidationException("Deck with id " + deck.getId() + " is not valid for match play.");
        }
    }
}
