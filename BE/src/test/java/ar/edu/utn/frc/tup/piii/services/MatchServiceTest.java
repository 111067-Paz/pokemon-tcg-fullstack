package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.CreateMatchRequest;
import ar.edu.utn.frc.tup.piii.dtos.JoinMatchRequest;
import ar.edu.utn.frc.tup.piii.dtos.LobbyMatchDTO;
import ar.edu.utn.frc.tup.piii.dtos.MatchDTO;
import ar.edu.utn.frc.tup.piii.entities.Deck;
import ar.edu.utn.frc.tup.piii.entities.MatchEntity;
import ar.edu.utn.frc.tup.piii.entities.User;
import ar.edu.utn.frc.tup.piii.enums.MatchStatus;
import ar.edu.utn.frc.tup.piii.exceptions.*;
import ar.edu.utn.frc.tup.piii.repositories.MatchRepository;
import ar.edu.utn.frc.tup.piii.services.impl.MatchServiceImpl;
import ar.edu.utn.frc.tup.piii.mappers.MatchMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MatchServiceTest {

    @Mock
    private MatchRepository matchRepository;

    @Mock
    private MatchMapper matchMapper;

    @Mock
    private UserService userService;

    @Mock
    private DeckService deckService;

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private MatchServiceImpl matchService;

    private CreateMatchRequest createMatchRequest;
    private JoinMatchRequest joinMatchRequest;
    private MatchEntity matchEntity;
    private MatchDTO matchDTO;

    @BeforeEach
    void setUp() {
        createMatchRequest = new CreateMatchRequest(1L, null);
        joinMatchRequest = new JoinMatchRequest(1L);

        matchEntity = new MatchEntity();
        matchEntity.setId(1L);
        matchEntity.setStatus(MatchStatus.WAITING);
        matchEntity.setPlayer1(null);
        matchEntity.setPlayer2(null);
        matchEntity.setDeck1(null);
        matchEntity.setDeck2(null);

        matchDTO = new MatchDTO(1L, MatchStatus.WAITING, null, null, null, null, 1L, null, false, false, null, null, null);
    }

    @Test
    void createMatch_Success() {
        // Given
        User player = mock(User.class);
        Deck deck = mock(Deck.class);
        when(userService.getEntityById(10L)).thenReturn(player);
        when(deckService.getEntityById(1L)).thenReturn(deck);
        when(player.getId()).thenReturn(10L);
        when(deck.getOwner()).thenReturn(player);
        when(deck.isValid()).thenReturn(true);
        when(matchRepository.save(any(MatchEntity.class))).thenReturn(matchEntity);
        when(matchMapper.toDTO(matchEntity)).thenReturn(matchDTO);

        // When
        MatchDTO result = matchService.createMatch(10L, createMatchRequest);

        // Then
        assertNotNull(result);
        assertEquals(1L, result.id());
        assertEquals(MatchStatus.WAITING, result.status());
        assertEquals(1L, result.deck1Id());

        verify(userService, times(1)).getEntityById(10L);
        verify(deckService, times(1)).getEntityById(1L);
        verify(matchRepository, times(1)).save(any(MatchEntity.class));
        verify(matchMapper, times(1)).toDTO(matchEntity);
    }

    @Test
    void createMatch_DeckOwnedByAnotherUser_ThrowsDeckAccessDeniedException() {
        // Given
        User player = mock(User.class);
        User owner = mock(User.class);
        Deck deck = mock(Deck.class);
        when(userService.getEntityById(10L)).thenReturn(player);
        when(deckService.getEntityById(1L)).thenReturn(deck);
        when(player.getId()).thenReturn(10L);
        when(deck.getOwner()).thenReturn(owner);
        when(owner.getId()).thenReturn(99L);
        when(deck.getId()).thenReturn(1L);

        // When & Then
        assertThrows(DeckAccessDeniedException.class, () -> {
            matchService.createMatch(10L, createMatchRequest);
        });

        verify(matchRepository, never()).save(any(MatchEntity.class));
    }

    @Test
    void createMatch_InvalidDeck_ThrowsDeckValidationException() {
        // Given
        User player = mock(User.class);
        Deck deck = mock(Deck.class);
        when(userService.getEntityById(10L)).thenReturn(player);
        when(deckService.getEntityById(1L)).thenReturn(deck);
        when(player.getId()).thenReturn(10L);
        when(deck.getOwner()).thenReturn(player);
        when(deck.isValid()).thenReturn(false);
        when(deck.getId()).thenReturn(1L);

        // When & Then
        assertThrows(DeckValidationException.class, () -> {
            matchService.createMatch(10L, createMatchRequest);
        });

        verify(matchRepository, never()).save(any(MatchEntity.class));
    }

    @Test
    void joinMatch_Success() {
        // Given
        User player = mock(User.class);
        Deck deck = mock(Deck.class);
        when(userService.getEntityById(20L)).thenReturn(player);
        when(deckService.getEntityById(1L)).thenReturn(deck);
        when(player.getId()).thenReturn(20L);
        when(deck.getOwner()).thenReturn(player);
        when(deck.isValid()).thenReturn(true);
        when(matchRepository.findById(1L)).thenReturn(Optional.of(matchEntity));
        when(matchRepository.save(any(MatchEntity.class))).thenReturn(matchEntity);
        when(matchMapper.toDTO(matchEntity)).thenReturn(matchDTO);

        // When
        MatchDTO result = matchService.joinMatch(1L, 20L, joinMatchRequest);

        // Then
        assertNotNull(result);
        assertEquals(1L, result.id());
        assertEquals(MatchStatus.WAITING, result.status());

        verify(matchRepository, times(1)).findById(1L);
        verify(userService, times(1)).getEntityById(20L);
        verify(deckService, times(1)).getEntityById(1L);
        verify(matchRepository, times(1)).save(any(MatchEntity.class));
        verify(matchMapper, times(1)).toDTO(matchEntity);
    }

    @Test
    void joinMatch_DeckOwnedByAnotherUser_ThrowsDeckAccessDeniedException() {
        // Given
        User player = mock(User.class);
        User owner = mock(User.class);
        Deck deck = mock(Deck.class);
        when(matchRepository.findById(1L)).thenReturn(Optional.of(matchEntity));
        when(userService.getEntityById(20L)).thenReturn(player);
        when(deckService.getEntityById(1L)).thenReturn(deck);
        when(player.getId()).thenReturn(20L);
        when(deck.getOwner()).thenReturn(owner);
        when(owner.getId()).thenReturn(99L);
        when(deck.getId()).thenReturn(1L);

        // When & Then
        assertThrows(DeckAccessDeniedException.class, () -> {
            matchService.joinMatch(1L, 20L, joinMatchRequest);
        });

        verify(matchRepository, never()).save(any(MatchEntity.class));
    }

    @Test
    void joinMatch_InvalidDeck_ThrowsDeckValidationException() {
        // Given
        User player = mock(User.class);
        Deck deck = mock(Deck.class);
        when(matchRepository.findById(1L)).thenReturn(Optional.of(matchEntity));
        when(userService.getEntityById(20L)).thenReturn(player);
        when(deckService.getEntityById(1L)).thenReturn(deck);
        when(player.getId()).thenReturn(20L);
        when(deck.getOwner()).thenReturn(player);
        when(deck.isValid()).thenReturn(false);
        when(deck.getId()).thenReturn(1L);

        // When & Then
        assertThrows(DeckValidationException.class, () -> {
            matchService.joinMatch(1L, 20L, joinMatchRequest);
        });

        verify(matchRepository, never()).save(any(MatchEntity.class));
    }

    @Test
    void joinMatch_MatchNotFound_ThrowsException() {
        // Given
        when(matchRepository.findById(1L)).thenReturn(Optional.empty());

        // When & Then
        MatchNotFoundException exception = assertThrows(MatchNotFoundException.class, () -> {
            matchService.joinMatch(1L, 20L, joinMatchRequest);
        });

        assertEquals("Match not found with ID: 1", exception.getMessage());
        verify(matchRepository, times(1)).findById(1L);
    }

    @Test
    void joinMatch_MatchNotWaiting_ThrowsException() {
        // Given
        MatchEntity activeMatch = new MatchEntity();
        activeMatch.setId(1L);
        activeMatch.setStatus(MatchStatus.ACTIVE);

        when(matchRepository.findById(1L)).thenReturn(Optional.of(activeMatch));

        // When & Then
        MatchNotJoinableException exception = assertThrows(MatchNotJoinableException.class, () -> {
            matchService.joinMatch(1L, 20L, joinMatchRequest);
        });

        assertEquals("Match with ID: 1 is not available to join", exception.getMessage());
        verify(matchRepository, times(1)).findById(1L);
        verify(matchRepository, never()).save(any(MatchEntity.class));
    }

    @Test
    void joinMatch_MatchAlreadyFull_ThrowsException() {
        // Given
        MatchEntity fullMatch = new MatchEntity();
        fullMatch.setId(1L);
        fullMatch.setStatus(MatchStatus.WAITING);
        fullMatch.setPlayer1(mock(User.class));
        fullMatch.setPlayer2(mock(User.class)); // Already has player 2
        fullMatch.setDeck1(mock(Deck.class));
        fullMatch.setDeck2(mock(Deck.class));

        when(matchRepository.findById(1L)).thenReturn(Optional.of(fullMatch));

        // When & Then
        MatchAlreadyFullException exception = assertThrows(MatchAlreadyFullException.class, () -> {
            matchService.joinMatch(1L, 20L, joinMatchRequest);
        });

        assertEquals("Match with ID: 1 is already full", exception.getMessage());
        verify(matchRepository, times(1)).findById(1L);
        verify(matchRepository, never()).save(any(MatchEntity.class));
    }

    @Test
    void joinMatch_BothPlayersSet_ChangesStatusToSetup() {
        // Given
        User joiningPlayer = mock(User.class);
        Deck joiningDeck = mock(Deck.class);

        MatchEntity matchWithPlayer1 = new MatchEntity();
        matchWithPlayer1.setId(1L);
        matchWithPlayer1.setStatus(MatchStatus.WAITING);
        matchWithPlayer1.setPlayer1(mock(User.class)); // Player 1 already set
        matchWithPlayer1.setPlayer2(null);
        matchWithPlayer1.setDeck1(mock(Deck.class));
        matchWithPlayer1.setDeck2(null);

        MatchDTO setupDTO = new MatchDTO(
            1L, MatchStatus.SETUP, 10L, "player1", 20L, "player2", 1L, 2L, false, false, null, null, null
        );

        when(userService.getEntityById(20L)).thenReturn(joiningPlayer);
        when(deckService.getEntityById(1L)).thenReturn(joiningDeck);
        when(joiningPlayer.getId()).thenReturn(20L);
        when(joiningDeck.getOwner()).thenReturn(joiningPlayer);
        when(joiningDeck.isValid()).thenReturn(true);
        when(matchRepository.findById(1L)).thenReturn(Optional.of(matchWithPlayer1));
        when(matchRepository.save(any(MatchEntity.class))).thenReturn(matchWithPlayer1);
        when(matchMapper.toDTO(matchWithPlayer1)).thenReturn(setupDTO);

        // When
        MatchDTO result = matchService.joinMatch(1L, 20L, joinMatchRequest);

        // Then
        assertNotNull(result);
        assertEquals(MatchStatus.SETUP, result.status());

        verify(matchRepository, times(1)).findById(1L);
        verify(userService, times(1)).getEntityById(20L);
        verify(deckService, times(1)).getEntityById(1L);
        verify(matchRepository, times(1)).save(any(MatchEntity.class));
        verify(matchMapper, times(1)).toDTO(matchWithPlayer1);
    }

    @Test
    void getMatch_Success() {
        // Given
        when(matchRepository.findById(1L)).thenReturn(Optional.of(matchEntity));
        when(matchMapper.toDTO(matchEntity)).thenReturn(matchDTO);

        // When
        MatchDTO result = matchService.getMatch(1L);

        // Then
        assertNotNull(result);
        assertEquals(1L, result.id());

        verify(matchRepository, times(1)).findById(1L);
        verify(matchMapper, times(1)).toDTO(matchEntity);
    }

    @Test
    void getMatch_NotFound_ThrowsException() {
        // Given
        when(matchRepository.findById(1L)).thenReturn(Optional.empty());

        // When & Then
        MatchNotFoundException exception = assertThrows(MatchNotFoundException.class, () -> {
            matchService.getMatch(1L);
        });

        assertEquals("Match not found with ID: 1", exception.getMessage());
        verify(matchRepository, times(1)).findById(1L);
    }

    @Test
    void getAvailableMatches_Success() {
        // Given
        List<MatchEntity> availableMatches = List.of(matchEntity);
        LobbyMatchDTO lobbyDTO = new LobbyMatchDTO(1L, MatchStatus.WAITING, null, null, null, null);
        when(matchRepository.findAvailableMatches(any(java.time.LocalDateTime.class))).thenReturn(availableMatches);
        when(matchMapper.toLobbyDTO(matchEntity)).thenReturn(lobbyDTO);

        // When
        List<LobbyMatchDTO> result = matchService.getAvailableMatches();

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).id());

        verify(matchRepository, times(1)).findAvailableMatches(any(java.time.LocalDateTime.class));
        verify(matchMapper, times(1)).toLobbyDTO(matchEntity);
    }

    @Test
    void joinMatch_PlayerAlreadyInMatch_ThrowsException() {
        // Given
        User player1 = mock(User.class);
        when(player1.getId()).thenReturn(20L);
        matchEntity.setPlayer1(player1);
        when(matchRepository.findById(1L)).thenReturn(Optional.of(matchEntity));

        // When & Then
        PlayerAlreadyInMatchException exception = assertThrows(PlayerAlreadyInMatchException.class, () -> {
            matchService.joinMatch(1L, 20L, joinMatchRequest);
        });
        assertEquals("Player with ID: 20 is already in match with ID: 1", exception.getMessage());
        verify(matchRepository, never()).save(any(MatchEntity.class));
    }

    @Test
    void deleteMatch_Success() {
        // Given
        User player1 = mock(User.class);
        when(player1.getId()).thenReturn(10L);
        matchEntity.setPlayer1(player1);
        when(matchRepository.findById(1L)).thenReturn(Optional.of(matchEntity));

        // When
        matchService.deleteMatch(1L, 10L);

        // Then
        verify(matchRepository, times(1)).delete(matchEntity);
    }

    @Test
    void deleteMatch_NotFound_ThrowsException() {
        when(matchRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(MatchNotFoundException.class, () -> matchService.deleteMatch(1L, 10L));
        verify(matchRepository, never()).delete(any());
    }

    @Test
    void deleteMatch_NotOwner_ThrowsException() {
        User player1 = mock(User.class);
        when(player1.getId()).thenReturn(99L);
        matchEntity.setPlayer1(player1);
        when(matchRepository.findById(1L)).thenReturn(Optional.of(matchEntity));

        assertThrows(DeckAccessDeniedException.class, () -> matchService.deleteMatch(1L, 10L));
        verify(matchRepository, never()).delete(any());
    }

    @Test
    void deleteMatch_AlreadyHasPlayer2_ThrowsException() {
        User player1 = mock(User.class);
        when(player1.getId()).thenReturn(10L);
        matchEntity.setPlayer1(player1);
        matchEntity.setPlayer2(mock(User.class));
        when(matchRepository.findById(1L)).thenReturn(Optional.of(matchEntity));

        assertThrows(MatchNotJoinableException.class, () -> matchService.deleteMatch(1L, 10L));
        verify(matchRepository, never()).delete(any());
    }

    @Test
    void getCurrentMatches_Success() {
        // Given
        Long userId = 10L;
        MatchEntity activeMatch = new MatchEntity();
        activeMatch.setId(2L);
        activeMatch.setStatus(MatchStatus.ACTIVE);
        
        when(matchRepository.findCurrentMatchesForUser(userId)).thenReturn(List.of(activeMatch));
        when(matchMapper.toDTO(activeMatch)).thenReturn(
                new MatchDTO(2L, MatchStatus.ACTIVE, userId, "player1", 11L, "player2", 1L, 2L, true, true, null, null, null)
        );

        // When
        List<MatchDTO> result = matchService.getCurrentMatches(userId);

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(2L, result.get(0).id());
        assertEquals(MatchStatus.ACTIVE, result.get(0).status());
        
        verify(matchRepository, times(1)).findCurrentMatchesForUser(userId);
        verify(matchMapper, times(1)).toDTO(activeMatch);
    }
}

