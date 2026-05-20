package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.enums.CardSupertype;
import ar.edu.utn.frc.tup.piii.enums.PokemonStage;
import ar.edu.utn.frc.tup.piii.services.CardCacheService;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(SpringExtension.class)
@WebMvcTest(CardController.class)
class CardControllerTest {

  @MockitoBean
  private CardCacheService cardCacheService;

  @Autowired
  private MockMvc mockMvc;

  @Test
  @DisplayName("GET /api/cards returns 200 with a sample CardDTO list")
  void getCards_returns200_withCardList() throws Exception {

    CardDTO dto = new CardDTO(
            UUID.randomUUID(),
            "c-1",
            "Sample Card",
            CardSupertype.POKEMON,
            List.of("Basic"),
            null,
            null,
            "xy1",
            "XY1",
            60,
            PokemonStage.BASIC,
            null,
            false,
            false,
            0,
            null,
            null,
            List.of(),
            List.of(),
            null,
            false,
            null,
            null
    );

    when(cardCacheService.findAll(any()))
            .thenReturn(List.of(dto));

    mockMvc.perform(
                    get("/api/cards")
                            .param("setCode", "xy1")
            )
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].name").value("Sample Card"));
  }
}