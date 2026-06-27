package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.response.RankingEntryDTO;
import ar.edu.utn.frc.tup.piii.services.RankingService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@Tag("unit")
@DisplayName("RankingController")
class RankingControllerTest {

    @Mock
    private RankingService rankingService;

    @InjectMocks
    private RankingController rankingController;

    @Test
    @DisplayName("GET /api/ranking returns 200 with the ranking list")
    void getRanking_returnsRankingList() {
        // GIVEN
        List<RankingEntryDTO> expected = List.of(
                RankingEntryDTO.builder().position(1).username("alice").gamesPlayed(5).wins(4).winRate(0.8).build()
        );
        when(rankingService.getRanking()).thenReturn(expected);

        // WHEN
        ResponseEntity<List<RankingEntryDTO>> response = rankingController.getRanking();

        // THEN
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(expected, response.getBody());
        verify(rankingService).getRanking();
    }

    @Test
    @DisplayName("GET /api/ranking returns 200 with an empty list when no one qualifies")
    void getRanking_whenNoOneQualifies_returnsEmptyList() {
        // GIVEN
        when(rankingService.getRanking()).thenReturn(List.of());

        // WHEN
        ResponseEntity<List<RankingEntryDTO>> response = rankingController.getRanking();

        // THEN
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(0, response.getBody().size());
    }
}
