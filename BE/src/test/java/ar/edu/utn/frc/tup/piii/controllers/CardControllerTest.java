package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.dtos.card.CardSearchRequest;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.PokemonStage;
import ar.edu.utn.frc.tup.piii.services.CardCacheService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class CardControllerTest {

  private static final UUID CARD_ID = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

  @Mock
  private CardCacheService cardCacheService;

  @InjectMocks
  private CardController cardController;

  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    mockMvc = MockMvcBuilders.standaloneSetup(cardController).build();
  }

  @Test
  @DisplayName("GET /api/cards returns 200 with a sample CardDTO list")
  void getCards_returns200_withCardList() throws Exception {
    // GIVEN
    CardDTO dto = CardDTO.builder()
        .id(CARD_ID)
        .apiId("c-1")
        .name("Sample Card")
        .supertype(CardSupertype.POKEMON)
        .subtypes(List.of("Basic"))
        .setCode("xy1")
        .setName("XY1")
        .hp(60)
        .stage(PokemonStage.BASIC)
        .isEx(false)
        .isMega(false)
        .retreatCost(0)
        .attacks(List.of())
        .abilities(List.of())
        .build();

    when(cardCacheService.findAll(any())).thenReturn(List.of(dto));

    // WHEN
    mockMvc.perform(
                    get("/api/cards")
                            .param("setCode", "xy1")
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].name").value("Sample Card"));

    // THEN
    verify(cardCacheService).findAll(any());
  }

  @Test
  @DisplayName("GET /api/cards uses filters from query params")
  void getCards_usesFiltersFromQueryParams() throws Exception {
    // GIVEN
    when(cardCacheService.findAll(any())).thenReturn(List.of());
    ArgumentCaptor<CardSearchRequest> captor = ArgumentCaptor.forClass(CardSearchRequest.class);

    // WHEN
    mockMvc.perform(
                    get("/api/cards")
                            .param("setCode", "xy1")
                            .param("name", "Pikachu")
                            .param("supertype", "POKEMON")
            )
            .andExpect(status().isOk());

    // THEN
    verify(cardCacheService).findAll(captor.capture());
    CardSearchRequest captured = captor.getValue();
    assertEquals("xy1", captured.getSetCode());
    assertEquals("Pikachu", captured.getName());
    assertEquals(CardSupertype.POKEMON, captured.getSupertype());
  }

  @Test
  @DisplayName("GET /api/cards/{id} returns 200 with card DTO")
  void getCard_returns200_withCard() throws Exception {
    // GIVEN
    CardDTO dto = CardDTO.builder()
        .id(CARD_ID)
        .apiId("c-1")
        .name("Sample Card")
        .supertype(CardSupertype.POKEMON)
        .subtypes(List.of("Basic"))
        .setCode("xy1")
        .setName("XY1")
        .hp(60)
        .stage(PokemonStage.BASIC)
        .isEx(false)
        .isMega(false)
        .retreatCost(0)
        .attacks(List.of())
        .abilities(List.of())
        .build();
    when(cardCacheService.findById(CARD_ID)).thenReturn(dto);

    // WHEN
    mockMvc.perform(get("/api/cards/{id}", CARD_ID))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(CARD_ID.toString()))
            .andExpect(jsonPath("$.name").value("Sample Card"));

    // THEN
    verify(cardCacheService).findById(CARD_ID);
  }

  @Test
  @DisplayName("POST /api/cards/import/{setCode} returns 200")
  void importCards_returns200() throws Exception {
    // GIVEN
    String setCode = "xy1";

    // WHEN
    mockMvc.perform(post("/api/cards/import/{setCode}", setCode))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").value("Cards imported successfully for set: xy1"));

    // THEN
    verify(cardCacheService).loadCardsFromApi(eq(setCode));
  }
}
