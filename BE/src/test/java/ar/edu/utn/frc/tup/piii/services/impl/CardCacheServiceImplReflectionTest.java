package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.card.CardSearchRequest;
import ar.edu.utn.frc.tup.piii.entities.Card;
import ar.edu.utn.frc.tup.piii.entities.PokemonCard;
import ar.edu.utn.frc.tup.piii.external.CardMapper;
import ar.edu.utn.frc.tup.piii.external.PokemonTcgApiClient;
import ar.edu.utn.frc.tup.piii.mappers.CardDtoMapper;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.services.filter.CardQueryHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CardCacheServiceImplReflectionTest {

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
  @DisplayName("resolveCards: when request is null returns repository list")
  void resolveCards_whenRequestNull_returnsRepositoryList() {
    // GIVEN
    List<Card> expected = List.of(new PokemonCard());
    when(cardRepository.findAll()).thenReturn(expected);

    // WHEN
    List<Card> result = invokeResolveCards(cardCacheService, null);

    // THEN
    assertEquals(expected, result);
  }

  @Test
  @DisplayName("resolveCards: when handler matches returns handler list")
  void resolveCards_whenHandlerMatches_returnsHandlerList() {
    // GIVEN
    CardSearchRequest request = CardSearchRequest.builder().setCode("xy1").build();
    List<Card> expected = List.of(new PokemonCard());
    when(cardQueryHandler.canHandle(request)).thenReturn(true);
    when(cardQueryHandler.execute(request)).thenReturn(expected);

    // WHEN
    List<Card> result = invokeResolveCards(cardCacheService, request);

    // THEN
    assertEquals(expected, result);
  }

  @Test
  @DisplayName("resolveCards: when no handler matches returns repository list")
  void resolveCards_whenNoHandlerMatches_returnsRepositoryList() {
    // GIVEN
    CardSearchRequest request = CardSearchRequest.builder().build();
    when(cardQueryHandler.canHandle(request)).thenReturn(false);
    when(cardRepository.findAll()).thenReturn(Collections.emptyList());

    // WHEN
    List<Card> result = invokeResolveCards(cardCacheService, request);

    // THEN
    assertEquals(Collections.emptyList(), result);
  }

  @SuppressWarnings("unchecked")
  private List<Card> invokeResolveCards(CardCacheServiceImpl service, CardSearchRequest request) {
    try {
      Method method = CardCacheServiceImpl.class.getDeclaredMethod("resolveCards", CardSearchRequest.class);
      method.setAccessible(true);
      return (List<Card>) method.invoke(service, request);
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }
}


