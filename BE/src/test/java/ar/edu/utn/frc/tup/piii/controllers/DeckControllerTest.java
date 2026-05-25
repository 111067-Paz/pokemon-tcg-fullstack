package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.validators.DeckValidationResult;
import ar.edu.utn.frc.tup.piii.validators.DeckValidatorService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class DeckControllerTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @MockitoBean
    private DeckValidatorService deckValidatorService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    void validate_shouldReturnValidationResult() throws Exception {
        when(deckValidatorService.validate(1L)).thenReturn(new DeckValidationResult(true, List.of()));

        mockMvc.perform(get("/api/decks/1/validate").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.errors").isEmpty());
    }
}
