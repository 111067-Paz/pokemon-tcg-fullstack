package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.entities.Card;
import ar.edu.utn.frc.tup.piii.entities.PokemonCard;
import ar.edu.utn.frc.tup.piii.external.PokemonTcgApiClient;
import ar.edu.utn.frc.tup.piii.external.PokemonTcgCardResponse;
import ar.edu.utn.frc.tup.piii.external.CardMapper;
import ar.edu.utn.frc.tup.piii.mappers.CardDtoMapper;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.services.impl.CardCacheServiceImpl;
import ar.edu.utn.frc.tup.piii.dtos.card.CardSearchRequest;
import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;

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

  @InjectMocks
  private CardCacheServiceImpl cardCacheService;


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
  @DisplayName("findAll: uses specification query when request has active filters")
  void findAll_usesSpecification_whenRequestHasFilters() {
    // GIVEN
    CardSearchRequest request = CardSearchRequest.builder().setCode("xy1").build();
    when(cardRepository.findAll(any(Specification.class))).thenReturn(List.of(new PokemonCard()));
    when(cardDtoMapper.toDTOList(any())).thenReturn(Collections.emptyList());

    // WHEN
    cardCacheService.findAll(request);

    // THEN
    verify(cardRepository).findAll(any(Specification.class));
    verify(cardDtoMapper).toDTOList(any());
  }

  @Test
  @DisplayName("findAll: uses standard findAll when request has no active filters")
  void findAll_usesStandardFindAll_whenRequestHasNoActiveFilters() {
    // GIVEN
    CardSearchRequest request = CardSearchRequest.builder().build();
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
}
