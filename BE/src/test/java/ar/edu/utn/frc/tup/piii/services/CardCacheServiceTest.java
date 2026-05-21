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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Arrays;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CardCacheServiceTest {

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

  private CardCacheServiceImpl cardCacheService;

  @BeforeEach
  void setup() {
    // initialize mocks if needed (Mockito with JUnit 5 and MockitoExtension handles this)
    cardCacheService = new CardCacheServiceImpl(
        cardRepository,
        pokemonTcgApiClient,
        cardMapper,
        cardDtoMapper,
        Arrays.asList(cardQueryHandler)
    );
  }

  @Test
  @DisplayName("loadCardsFromApi: saves new cards when not in DB")
  void loadCardsFromApi_savesNewCards_whenNotInDb() {
    // GIVEN
    PokemonTcgCardResponse response = Mockito.mock(PokemonTcgCardResponse.class);
    when(pokemonTcgApiClient.getCardsBySet("xy1")).thenReturn(List.of(response));
    when(response.getId()).thenReturn("card-01");
    PokemonCard mapped = new PokemonCard();
    mapped.setApiId("card-01");
    when(cardMapper.toEntity(response)).thenReturn(mapped);
    when(cardRepository.existsByApiId("card-01")).thenReturn(false);
    when(cardRepository.save(any(Card.class))).thenReturn(mapped);

    // WHEN
    cardCacheService.loadCardsFromApi("xy1");

    // THEN
    verify(cardRepository).save(any(Card.class));
  }

  @Test
  @DisplayName("loadCardsFromApi: skips duplicates when card already exists in DB")
  void loadCardsFromApi_skipsExistingCards_whenAlreadyInDb() {
    // GIVEN
    PokemonTcgCardResponse response = Mockito.mock(PokemonTcgCardResponse.class);
    when(pokemonTcgApiClient.getCardsBySet("xy1")).thenReturn(List.of(response));
    when(response.getId()).thenReturn("card-01");
    when(cardRepository.existsByApiId("card-01")).thenReturn(true);

    // WHEN
    cardCacheService.loadCardsFromApi("xy1");

    // THEN
    verify(cardRepository, times(0)).save(any(Card.class));
  }

  @Test
  @DisplayName("loadCardsFromApi_handlesEmptyResponse_gracefully")
  void loadCardsFromApi_handlesEmptyResponse_gracefully() {
    // GIVEN
    when(pokemonTcgApiClient.getCardsBySet("xy1")).thenReturn(List.of());

    // WHEN
    cardCacheService.loadCardsFromApi("xy1");

    // THEN
    verify(cardRepository, never()).save(any(Card.class));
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
}
