package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.entities.Card;
import ar.edu.utn.frc.tup.piii.entities.PokemonCard;
import ar.edu.utn.frc.tup.piii.external.PokemonTcgApiClient;
import ar.edu.utn.frc.tup.piii.external.PokemonTcgCardResponse;
import ar.edu.utn.frc.tup.piii.external.CardMapper;
import ar.edu.utn.frc.tup.piii.mappers.CardDtoMapper;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.services.impl.CardCacheServiceImpl;
import ar.edu.utn.frc.tup.piii.services.filter.CardQueryHandler;
import ar.edu.utn.frc.tup.piii.dtos.card.CardSearchRequest;
import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(MockitoExtension.class)
class CardCacheServiceTest {

  private static final UUID CARD_ID = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");

  @Mock
  private CardRepository cardRepository;

  @Mock
  private PokemonTcgApiClient pokemonTcgApiClient;

  @Mock
  private CardMapper cardMapper;

  @Mock
  private CardDtoMapper cardDtoMapper;

  @Mock
  private CardQueryHandler cardQueryHandler;

  @Mock
  private CardQueryHandler secondCardQueryHandler;

  @Spy
  private List<CardQueryHandler> handlers = new ArrayList<>();

  @InjectMocks
  private CardCacheServiceImpl cardCacheService;

  @BeforeEach
  void setUp() {
    handlers.clear();
    handlers.add(cardQueryHandler);
  }


  @Test
  @DisplayName("loadCardsFromApi: saves new cards in batch when not in DB")
  void loadCardsFromApi_savesNewCards_whenNotInDb() {
    // GIVEN
    PokemonTcgCardResponse response = Mockito.mock(PokemonTcgCardResponse.class);
    when(pokemonTcgApiClient.getCardsBySet("xy1")).thenReturn(List.of(response));
    when(response.getId()).thenReturn("card-01");
    when(cardRepository.findBySetCode("xy1")).thenReturn(Collections.emptyList());
    PokemonCard mapped = new PokemonCard();
    mapped.setApiId("card-01");
    when(cardMapper.toEntity(response)).thenReturn(mapped);
    when(cardRepository.saveAll(any())).thenReturn(List.of(mapped));

    // WHEN
    cardCacheService.loadCardsFromApi("xy1");

    // THEN
    verify(cardRepository).saveAll(any());
    verify(cardRepository, never()).save(any(Card.class));
  }

  @Test
  @DisplayName("loadCardsFromApi: skips duplicates when card already exists in DB")
  void loadCardsFromApi_skipsExistingCards_whenAlreadyInDb() {
    // GIVEN
    PokemonTcgCardResponse response = Mockito.mock(PokemonTcgCardResponse.class);
    when(pokemonTcgApiClient.getCardsBySet("xy1")).thenReturn(List.of(response));
    when(response.getId()).thenReturn("card-01");
    PokemonCard existing = new PokemonCard();
    existing.setApiId("card-01");
    when(cardRepository.findBySetCode("xy1")).thenReturn(List.of(existing));

    // WHEN
    cardCacheService.loadCardsFromApi("xy1");

    // THEN
    verify(cardRepository, never()).saveAll(any());
  }

  @Test
  @DisplayName("loadCardsFromApi: handles empty API response gracefully")
  void loadCardsFromApi_handlesEmptyResponse_gracefully() {
    // GIVEN
    when(pokemonTcgApiClient.getCardsBySet("xy1")).thenReturn(List.of());
    when(cardRepository.findBySetCode("xy1")).thenReturn(Collections.emptyList());

    // WHEN
    cardCacheService.loadCardsFromApi("xy1");

    // THEN
    verify(cardRepository, never()).saveAll(any());
  }

  @Test
  @DisplayName("findAll: uses handler when request matches")
  void findAll_usesHandler_whenRequestMatches() {
    // GIVEN
    CardSearchRequest request = CardSearchRequest.builder().setCode("xy1").build();
    when(cardQueryHandler.canHandle(request)).thenReturn(true);
    when(cardQueryHandler.execute(request)).thenReturn(List.of(new PokemonCard()));
    when(cardDtoMapper.toDTOList(any())).thenReturn(Collections.emptyList());

    // WHEN
    cardCacheService.findAll(request);

    // THEN
    verify(cardQueryHandler).execute(request);
    verify(cardDtoMapper).toDTOList(any());
  }

  @Test
  @DisplayName("findAll: falls back to repository when no handler matches")
  void findAll_fallbacksToRepository_whenNoHandlerMatches() {
    // GIVEN
    CardSearchRequest request = CardSearchRequest.builder().build();
    when(cardQueryHandler.canHandle(request)).thenReturn(false);
    when(cardRepository.findAll()).thenReturn(Collections.emptyList());
    when(cardDtoMapper.toDTOList(any())).thenReturn(Collections.emptyList());

    // WHEN
    cardCacheService.findAll(request);

    // THEN
    verify(cardRepository).findAll();
    verify(cardDtoMapper).toDTOList(any());
  }

  @Test
  @DisplayName("findAll: returns all cards from repository when request is null")
  void findAll_returnsAllCards_whenRequestIsNull() {
    // GIVEN
    when(cardRepository.findAll()).thenReturn(Collections.emptyList());
    when(cardDtoMapper.toDTOList(any())).thenReturn(Collections.emptyList());

    // WHEN
    cardCacheService.findAll(null);

    // THEN
    verify(cardRepository).findAll();
    verify(cardDtoMapper).toDTOList(any());
  }

  @Test
  @DisplayName("findById: returns mapped DTO when card exists")
  void findById_returnsDto_whenCardExists() {
    // GIVEN
    PokemonCard card = new PokemonCard();
    card.setId(CARD_ID);
    CardDTO dto = new CardDTO();
    dto.setId(CARD_ID);
    when(cardRepository.findById(CARD_ID)).thenReturn(Optional.of(card));
    when(cardDtoMapper.toDTO(card)).thenReturn(dto);

    // WHEN
    CardDTO result = cardCacheService.findById(CARD_ID);

    // THEN
    assertEquals(CARD_ID, result.getId());
    verify(cardRepository).findById(CARD_ID);
    verify(cardDtoMapper).toDTO(card);
  }

  @Test
  @DisplayName("findById: throws GameNotFoundException when card missing")
  void findById_throwsGameNotFoundException_whenMissing() {
    // GIVEN
    when(cardRepository.findById(CARD_ID)).thenReturn(Optional.empty());

    // WHEN & THEN
    assertThrows(ar.edu.utn.frc.tup.piii.exceptions.GameNotFoundException.class, () ->
        cardCacheService.findById(CARD_ID)
    );
    verify(cardRepository).findById(CARD_ID);
  }

  @Test
  @DisplayName("findAll: intersects results from multiple handlers when they can handle the request")
  void findAll_intersectsResults_whenMultipleHandlersMatch() {
    // GIVEN
    handlers.add(secondCardQueryHandler);
    CardSearchRequest request = CardSearchRequest.builder().setCode("xy1").name("Pikachu").build();

    PokemonCard card1 = new PokemonCard();
    card1.setId(UUID.randomUUID());
    card1.setName("Pikachu");

    PokemonCard card2 = new PokemonCard();
    card2.setId(UUID.randomUUID());
    card2.setName("Raichu");

    when(cardQueryHandler.canHandle(request)).thenReturn(true);
    when(cardQueryHandler.execute(request)).thenReturn(List.of(card1, card2));

    when(secondCardQueryHandler.canHandle(request)).thenReturn(true);
    when(secondCardQueryHandler.execute(request)).thenReturn(List.of(card1));

    when(cardDtoMapper.toDTOList(List.of(card1))).thenReturn(Collections.emptyList());

    // WHEN
    cardCacheService.findAll(request);

    // THEN
    verify(cardQueryHandler).execute(request);
    verify(secondCardQueryHandler).execute(request);
    verify(cardDtoMapper).toDTOList(List.of(card1));
  }
}
