package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.validators.DeckValidationResult;
import ar.edu.utn.frc.tup.piii.validators.DeckValidatorService;
import ar.edu.utn.frc.tup.piii.dtos.request.AddCardRequest;
import ar.edu.utn.frc.tup.piii.dtos.request.DeckCardRequest;
import ar.edu.utn.frc.tup.piii.dtos.request.DeckRequest;
import ar.edu.utn.frc.tup.piii.dtos.response.DeckCardDTO;
import ar.edu.utn.frc.tup.piii.dtos.response.DeckResponse;
import ar.edu.utn.frc.tup.piii.dtos.response.DeckSummaryDTO;
import ar.edu.utn.frc.tup.piii.services.DeckService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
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



import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class) //@SpringBootTest
class DeckControllerTest {

    @Mock
    private DeckService deckService;

    @InjectMocks
    private DeckController deckController;

    @Mock //Tenia @Autowired
    private WebApplicationContext webApplicationContext;

    @MockitoBean
    private DeckValidatorService deckValidatorService;

    private MockMvc mockMvc;
    private MockMvc mockMvc2;
    private ObjectMapper objectMapper;
    private DeckResponse mockResponse;
    private DeckSummaryDTO mockSummary;

    @BeforeEach
    void setUp() {
        mockMvc2 = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        mockMvc = MockMvcBuilders.standaloneSetup(deckController).build();
        objectMapper = new ObjectMapper();
        mockResponse = new DeckResponse(1L, "My Deck", "Description", 1L, "testuser",
                60, true, List.of(new DeckCardDTO(1L, "xy1-1", "Pikachu", 4)),
                LocalDateTime.now(), LocalDateTime.now());
        mockSummary = new DeckSummaryDTO(1L, "My Deck", "Description", 60, true, LocalDateTime.now());
    }

    @Test
    void getAllByOwner_shouldReturnList() throws Exception {
        when(deckService.findAllByOwner(1L)).thenReturn(List.of(mockSummary));

        mockMvc.perform(get("/api/decks").param("ownerId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("My Deck"));

        verify(deckService).findAllByOwner(1L);
    }

    @Test
    void getValidByOwner_shouldReturnList() throws Exception {
        when(deckService.findValidDecksByOwner(1L)).thenReturn(List.of(mockSummary));

        mockMvc.perform(get("/api/decks/valid").param("ownerId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));

        verify(deckService).findValidDecksByOwner(1L);
    }

    @Test
    void getById_shouldReturnDeck() throws Exception {
        when(deckService.findByIdForOwner(1L, 1L)).thenReturn(mockResponse);

        mockMvc.perform(get("/api/decks/1").param("ownerId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("My Deck"));

        verify(deckService).findByIdForOwner(1L, 1L);
    }

    @Test
    void create_shouldReturnCreated() throws Exception {
        DeckRequest request = new DeckRequest("New Deck", "Desc", List.of());
        when(deckService.create(eq(1L), any())).thenReturn(mockResponse);

        mockMvc.perform(post("/api/decks").param("ownerId", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));

        verify(deckService).create(eq(1L), any());
    }

    @Test
    void update_shouldReturnOk() throws Exception {
        DeckRequest request = new DeckRequest("Updated", "Desc", List.of());
        when(deckService.update(eq(1L), eq(1L), any())).thenReturn(mockResponse);

        mockMvc.perform(put("/api/decks/1").param("ownerId", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        verify(deckService).update(eq(1L), eq(1L), any());
    }

    @Test
    void addCard_shouldReturnOk() throws Exception {
        AddCardRequest request = new AddCardRequest("xy1-1", "Pikachu", 1);
        when(deckService.addCard(eq(1L), eq(1L), any())).thenReturn(mockResponse);

        mockMvc.perform(post("/api/decks/1/cards").param("ownerId", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        verify(deckService).addCard(eq(1L), eq(1L), any());
    }

    @Test
    void removeCard_shouldReturnOk() throws Exception {
        when(deckService.removeCard(1L, 1L, "xy1-1")).thenReturn(mockResponse);

        mockMvc.perform(delete("/api/decks/1/cards/xy1-1").param("ownerId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        verify(deckService).removeCard(1L, 1L, "xy1-1");
    }

    @Test
    void delete_shouldReturnNoContent() throws Exception {
        doNothing().when(deckService).delete(1L, 1L);

        mockMvc.perform(delete("/api/decks/1").param("ownerId", "1"))
                .andExpect(status().isNoContent());

        verify(deckService).delete(1L, 1L);
    }
    @Test
    void validate_shouldReturnValidationResult() throws Exception {
        when(deckValidatorService.validate(1L)).thenReturn(new DeckValidationResult(true, List.of()));

        mockMvc2.perform(get("/api/decks/1/validate").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.errors").isEmpty());
    }
}
