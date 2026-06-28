package ar.edu.utn.frc.tup.piii.services.match;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.entities.*;
import ar.edu.utn.frc.tup.piii.enums.GameStatus;
import ar.edu.utn.frc.tup.piii.enums.MatchStatus;
import ar.edu.utn.frc.tup.piii.exceptions.GameNotFoundException;
import ar.edu.utn.frc.tup.piii.exceptions.MatchNotFoundException;
import ar.edu.utn.frc.tup.piii.mappers.CardDtoMapper;
import ar.edu.utn.frc.tup.piii.repositories.MatchRepository;
import ar.edu.utn.frc.tup.piii.services.GamePersistenceService;
import ar.edu.utn.frc.tup.piii.services.game.GameState;
import ar.edu.utn.frc.tup.piii.services.game.setup.GameSetupService;
import ar.edu.utn.frc.tup.piii.websocket.WebSocketEventPublisher;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MatchSetupServiceTest {

    @Mock
    private MatchRepository matchRepository;

    @Mock
    private GameSetupService gameSetupService;

    @Mock
    private GamePersistenceService gamePersistenceService;

    @Mock
    private WebSocketEventPublisher webSocketEventPublisher;

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private CardDtoMapper cardDtoMapper;

    @InjectMocks
    private MatchSetupService matchSetupService;

    private MatchEntity match;
    private User p1;
    private User p2;

    @BeforeEach
    void setUp() {
        p1 = mock(User.class);
        lenient().when(p1.getId()).thenReturn(10L);

        p2 = mock(User.class);
        lenient().when(p2.getId()).thenReturn(20L);

        match = new MatchEntity();
        match.setId(1L);
        match.setPlayer1(p1);
        match.setPlayer2(p2);
        match.setStatus(MatchStatus.SETUP);
        match.setPlayer1Ready(false);
        match.setPlayer2Ready(false);
    }

    @Test
    void setPlayerReady_shouldThrowMatchNotFoundException_whenMatchDoesNotExist() {
        when(matchRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(MatchNotFoundException.class, () -> matchSetupService.setPlayerReady(1L, 10L));
        verify(matchRepository, never()).save(any());
    }

    @Test
    void setPlayerReady_shouldThrowIllegalStateException_whenMatchIsNotInSetupStatus() {
        match.setStatus(MatchStatus.ACTIVE);
        when(matchRepository.findById(1L)).thenReturn(Optional.of(match));

        assertThrows(IllegalStateException.class, () -> matchSetupService.setPlayerReady(1L, 10L));
        verify(matchRepository, never()).save(any());
    }

    @Test
    void setPlayerReady_shouldThrowIllegalArgumentException_whenPlayerIsNotParticipant() {
        when(matchRepository.findById(1L)).thenReturn(Optional.of(match));

        assertThrows(IllegalArgumentException.class, () -> matchSetupService.setPlayerReady(1L, 99L));
        verify(matchRepository, never()).save(any());
    }

    @Test
    void setPlayerReady_shouldMarkPlayer1ReadyAndBroadcastReadyUpdate_whenOnlyPlayer1MarksReady() {
        when(matchRepository.findById(1L)).thenReturn(Optional.of(match));

        matchSetupService.setPlayerReady(1L, 10L);

        assertTrue(match.isPlayer1Ready());
        assertFalse(match.isPlayer2Ready());

        verify(messagingTemplate, times(1)).convertAndSend(eq("/topic/matches/1"), any(Object.class));
        verify(gameSetupService, never()).initializeDecksAndDraw(any(), any(), any(), any(), any());
        verify(matchRepository, times(1)).save(match);
    }

    @Test
    void setPlayerReady_shouldMarkPlayer2ReadyAndBroadcastReadyUpdate_whenOnlyPlayer2MarksReady() {
        when(matchRepository.findById(1L)).thenReturn(Optional.of(match));

        matchSetupService.setPlayerReady(1L, 20L);

        assertFalse(match.isPlayer1Ready());
        assertTrue(match.isPlayer2Ready());

        verify(messagingTemplate, times(1)).convertAndSend(eq("/topic/matches/1"), any(Object.class));
        verify(gameSetupService, never()).initializeDecksAndDraw(any(), any(), any(), any(), any());
        verify(matchRepository, times(1)).save(match);
    }

    @Test
    void setPlayerReady_shouldStartGame_whenBothPlayersBecomeReady() throws Exception {
        match.setPlayer1Ready(true); // Player 1 is already ready
        
        Deck deck1 = mock(Deck.class);
        Deck deck2 = mock(Deck.class);
        match.setDeck1(deck1);
        match.setDeck2(deck2);

        DeckCard dc1 = mock(DeckCard.class);
        Card card1 = mock(Card.class);
        when(dc1.getCard()).thenReturn(card1);
        when(dc1.getQuantity()).thenReturn(2);
        when(deck1.getCards()).thenReturn(List.of(dc1));

        DeckCard dc2 = mock(DeckCard.class);
        Card card2 = mock(Card.class);
        when(dc2.getCard()).thenReturn(card2);
        when(dc2.getQuantity()).thenReturn(1);
        when(deck2.getCards()).thenReturn(List.of(dc2));

        CardDTO dto1 = CardDTO.builder().name("Card 1").build();
        CardDTO dto2 = CardDTO.builder().name("Card 2").build();
        when(cardDtoMapper.toDTO(card1)).thenReturn(dto1);
        when(cardDtoMapper.toDTO(card2)).thenReturn(dto2);

        GameState gameStateMock = new GameState();
        gameStateMock.setStatus(GameStatus.MULLIGAN_PENDING); // Will result in MatchStatus.SETUP
        
        when(gameSetupService.initializeDecksAndDraw(eq(1L), eq(10L), any(), eq(20L), any()))
                .thenReturn(gameStateMock);
        when(objectMapper.writeValueAsString(gameStateMock)).thenReturn("{\"status\":\"MULLIGAN_PENDING\"}");
        when(matchRepository.findById(1L)).thenReturn(Optional.of(match));

        matchSetupService.setPlayerReady(1L, 20L);

        assertTrue(match.isPlayer1Ready());
        assertTrue(match.isPlayer2Ready());
        assertEquals(MatchStatus.SETUP, match.getStatus());

        verify(gamePersistenceService, times(1)).saveSnapshot(1L, "{\"status\":\"MULLIGAN_PENDING\"}");
        verify(webSocketEventPublisher, times(1)).publishGameResult(eq(1L), eq(gameStateMock), any());
        verify(matchRepository, times(1)).save(match);
    }

    @Test
    void setPlayerReady_shouldThrowGameNotFoundException_whenDeckIsNull() {
        match.setPlayer1Ready(true);
        match.setDeck1(null);
        match.setDeck2(null);
        when(matchRepository.findById(1L)).thenReturn(Optional.of(match));

        GameNotFoundException exception = assertThrows(GameNotFoundException.class, () -> matchSetupService.setPlayerReady(1L, 20L));
        assertEquals("Deck is null — cannot expand for game setup", exception.getMessage());
    }

    @Test
    void setPlayerReady_shouldThrowRuntimeException_whenSerializationFails() throws Exception {
        match.setPlayer1Ready(true);
        Deck deck1 = mock(Deck.class);
        match.setDeck1(deck1);
        match.setDeck2(deck1);
        
        when(deck1.getCards()).thenReturn(List.of());
        GameState gameStateMock = new GameState();
        gameStateMock.setStatus(GameStatus.MULLIGAN_PENDING);
        when(gameSetupService.initializeDecksAndDraw(any(), any(), any(), any(), any())).thenReturn(gameStateMock);
        when(objectMapper.writeValueAsString(any())).thenThrow(new com.fasterxml.jackson.core.JsonProcessingException("Test serialization error") {});
        when(matchRepository.findById(1L)).thenReturn(Optional.of(match));

        RuntimeException exception = assertThrows(RuntimeException.class, () -> matchSetupService.setPlayerReady(1L, 20L));
        assertEquals("Failed to serialize initial game state", exception.getMessage());
    }

    @Test
    void setPlayerReady_shouldStartGame_ActiveStatus() throws Exception {
        match.setPlayer1Ready(true);
        Deck deck1 = mock(Deck.class);
        match.setDeck1(deck1);
        match.setDeck2(deck1);
        when(deck1.getCards()).thenReturn(List.of());
        GameState gameStateMock = new GameState();
        gameStateMock.setStatus(GameStatus.ACTIVE);
        when(gameSetupService.initializeDecksAndDraw(any(), any(), any(), any(), any())).thenReturn(gameStateMock);
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");
        when(matchRepository.findById(1L)).thenReturn(Optional.of(match));

        matchSetupService.setPlayerReady(1L, 20L);
        assertEquals(MatchStatus.ACTIVE, match.getStatus());
    }

    @Test
    void setPlayerReady_shouldStartGame_WaitingStatus() throws Exception {
        match.setPlayer1Ready(true);
        Deck deck1 = mock(Deck.class);
        match.setDeck1(deck1);
        match.setDeck2(deck1);
        when(deck1.getCards()).thenReturn(List.of());
        GameState gameStateMock = new GameState();
        gameStateMock.setStatus(GameStatus.WAITING);
        when(gameSetupService.initializeDecksAndDraw(any(), any(), any(), any(), any())).thenReturn(gameStateMock);
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");
        when(matchRepository.findById(1L)).thenReturn(Optional.of(match));

        matchSetupService.setPlayerReady(1L, 20L);
        assertEquals(MatchStatus.WAITING, match.getStatus());
    }

    @Test
    void setPlayerReady_shouldStartGame_FinishedStatus() throws Exception {
        match.setPlayer1Ready(true);
        Deck deck1 = mock(Deck.class);
        match.setDeck1(deck1);
        match.setDeck2(deck1);
        when(deck1.getCards()).thenReturn(List.of());
        GameState gameStateMock = new GameState();
        gameStateMock.setStatus(GameStatus.FINISHED);
        when(gameSetupService.initializeDecksAndDraw(any(), any(), any(), any(), any())).thenReturn(gameStateMock);
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");
        when(matchRepository.findById(1L)).thenReturn(Optional.of(match));

        matchSetupService.setPlayerReady(1L, 20L);
        assertEquals(MatchStatus.FINISHED, match.getStatus());
    }

    @Test
    void setPlayerReady_shouldSkipCard_whenCardIsNull() throws Exception {
        match.setPlayer1Ready(true);
        Deck deck1 = mock(Deck.class);
        match.setDeck1(deck1);
        match.setDeck2(deck1);
        DeckCard dc = mock(DeckCard.class);
        when(dc.getCard()).thenReturn(null);
        when(deck1.getCards()).thenReturn(List.of(dc));
        GameState gameStateMock = new GameState();
        gameStateMock.setStatus(GameStatus.ACTIVE);
        when(gameSetupService.initializeDecksAndDraw(any(), any(), any(), any(), any())).thenReturn(gameStateMock);
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");
        when(matchRepository.findById(1L)).thenReturn(Optional.of(match));

        matchSetupService.setPlayerReady(1L, 20L);
        assertEquals(MatchStatus.ACTIVE, match.getStatus());
    }

    @Test
    void setPlayerReady_nullParticipantUserIds() {
        match.setPlayer1(null);
        match.setPlayer2(null);
        when(matchRepository.findById(1L)).thenReturn(Optional.of(match));

        assertThrows(IllegalArgumentException.class, () -> matchSetupService.setPlayerReady(1L, 10L));
    }
}
