package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.CreateMatchRequest;
import ar.edu.utn.frc.tup.piii.dtos.JoinMatchRequest;
import ar.edu.utn.frc.tup.piii.dtos.LobbyMatchDTO;
import ar.edu.utn.frc.tup.piii.dtos.MatchDTO;
import ar.edu.utn.frc.tup.piii.entities.MatchEntity;
import ar.edu.utn.frc.tup.piii.enums.MatchStatus;
import ar.edu.utn.frc.tup.piii.repositories.MatchRepository;
import ar.edu.utn.frc.tup.piii.services.impl.MatchServiceImpl;
import ar.edu.utn.frc.tup.piii.services.mapper.MatchMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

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

    @InjectMocks
    private MatchServiceImpl matchService;

    private CreateMatchRequest createMatchRequest;
    private JoinMatchRequest joinMatchRequest;
    private MatchEntity matchEntity;
    private MatchDTO matchDTO;

    @BeforeEach
    void setUp() {
        createMatchRequest = new CreateMatchRequest(1L);
        joinMatchRequest = new JoinMatchRequest(1L);
        matchEntity = new MatchEntity();
        matchEntity.setId(1L);
        matchEntity.setStatus(MatchStatus.WAITING);
        matchEntity.setPlayer1Id(null);
        matchEntity.setPlayer2Id(null);
        matchEntity.setDeck1Id(1L);
        matchEntity.setDeck2Id(null);
        matchEntity.setCreatedAt(null);
        matchEntity.setUpdatedAt(null);
        
        matchDTO = new MatchDTO(1L, MatchStatus.WAITING, null, null, 1L, null, null, null);
    }

    @Test
    void createMatch_Success() {
        // Given
        when(matchRepository.save(any(MatchEntity.class))).thenReturn(matchEntity);
        when(matchMapper.toDTO(matchEntity)).thenReturn(matchDTO);

        // When
        MatchDTO result = matchService.createMatch(createMatchRequest);

        // Then
        assertNotNull(result);
        assertEquals(1L, result.id());
        assertEquals(MatchStatus.WAITING, result.status());
        assertEquals(1L, result.deck1Id());
        
        verify(matchRepository, times(1)).save(any(MatchEntity.class));
        verify(matchMapper, times(1)).toDTO(matchEntity);
    }

    @Test
    void joinMatch_Success() {
        // Given
        List<MatchEntity> availableMatches = List.of(matchEntity);
        when(matchRepository.findAvailableMatches()).thenReturn(availableMatches);
        when(matchRepository.save(any(MatchEntity.class))).thenReturn(matchEntity);
        when(matchMapper.toDTO(matchEntity)).thenReturn(matchDTO);

        // When
        MatchDTO result = matchService.joinMatch(joinMatchRequest);

        // Then
        assertNotNull(result);
        assertEquals(1L, result.id());
        assertEquals(MatchStatus.WAITING, result.status()); // Should still be WAITING since player2Id is null
        
        verify(matchRepository, times(1)).findAvailableMatches();
        verify(matchRepository, times(1)).save(any(MatchEntity.class));
        verify(matchMapper, times(1)).toDTO(matchEntity);
    }

    @Test
    void joinMatch_NoAvailableMatches_ThrowsException() {
        // Given
        when(matchRepository.findAvailableMatches()).thenReturn(List.of());

        // When & Then
        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            matchService.joinMatch(joinMatchRequest);
        });

        assertEquals("No available matches to join", exception.getMessage());
        verify(matchRepository, times(1)).findAvailableMatches();
    }

    @Test
    void joinMatch_MatchAlreadyFull_ThrowsException() {
        // Given
        MatchEntity fullMatch = new MatchEntity();
        fullMatch.setId(1L);
        fullMatch.setStatus(MatchStatus.WAITING);
        fullMatch.setPlayer1Id(10L);
        fullMatch.setPlayer2Id(20L); // Already has player 2
        fullMatch.setDeck1Id(1L);
        fullMatch.setDeck2Id(2L);
        
        List<MatchEntity> availableMatches = List.of(fullMatch);
        when(matchRepository.findAvailableMatches()).thenReturn(availableMatches);

        // When & Then
        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> {
            matchService.joinMatch(joinMatchRequest);
        });

        assertEquals("Match is already full", exception.getMessage());
        verify(matchRepository, times(1)).findAvailableMatches();
        verify(matchRepository, never()).save(any(MatchEntity.class));
    }

    @Test
    void joinMatch_BothPlayersSet_ChangesStatusToSetup() {
        // Given
        MatchEntity matchWithPlayer1 = new MatchEntity();
        matchWithPlayer1.setId(1L);
        matchWithPlayer1.setStatus(MatchStatus.WAITING);
        matchWithPlayer1.setPlayer1Id(10L); // Player 1 already set
        matchWithPlayer1.setPlayer2Id(null); // Player 2 will be added
        matchWithPlayer1.setDeck1Id(1L);
        matchWithPlayer1.setDeck2Id(null);
        
        MatchEntity updatedMatch = new MatchEntity();
        updatedMatch.setId(1L);
        updatedMatch.setStatus(MatchStatus.SETUP); // Status changed to SETUP
        updatedMatch.setPlayer1Id(10L);
        updatedMatch.setPlayer2Id(20L); // Player 2 now set
        updatedMatch.setDeck1Id(1L);
        updatedMatch.setDeck2Id(2L);
        
        List<MatchEntity> availableMatches = List.of(matchWithPlayer1);
        when(matchRepository.findAvailableMatches()).thenReturn(availableMatches);
        when(matchRepository.save(any(MatchEntity.class))).thenReturn(updatedMatch);
        when(matchMapper.toDTO(updatedMatch)).thenReturn(new MatchDTO(
            1L, MatchStatus.SETUP, 10L, 20L, 1L, 2L, null, null
        ));

        // When
        MatchDTO result = matchService.joinMatch(joinMatchRequest);

        // Then
        assertNotNull(result);
        assertEquals(MatchStatus.SETUP, result.status()); // Should be SETUP now
        
        verify(matchRepository, times(1)).findAvailableMatches();
        verify(matchRepository, times(1)).save(any(MatchEntity.class));
        verify(matchMapper, times(1)).toDTO(updatedMatch);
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
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> {
            matchService.getMatch(1L);
        });

        assertEquals("Match not found with ID: 1", exception.getMessage());
        verify(matchRepository, times(1)).findById(1L);
    }

    @Test
    void getAvailableMatches_Success() {
        // Given
        List<MatchEntity> availableMatches = List.of(matchEntity);
        when(matchRepository.findAvailableMatches()).thenReturn(availableMatches);
        when(matchMapper.toLobbyDTO(matchEntity)).thenReturn(new LobbyMatchDTO(1L, MatchStatus.WAITING, null, null));

        // When
        List<LobbyMatchDTO> result = matchService.getAvailableMatches();

        // Then
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals(1L, result.get(0).id());
        
        verify(matchRepository, times(1)).findAvailableMatches();
        verify(matchMapper, times(1)).toLobbyDTO(matchEntity);
    }
}