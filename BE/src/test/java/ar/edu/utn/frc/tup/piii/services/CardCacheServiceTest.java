package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.entities.Card;
import ar.edu.utn.frc.tup.piii.entities.PokemonCard;
import ar.edu.utn.frc.tup.piii.external.PokemonTcgApiClient;
import ar.edu.utn.frc.tup.piii.external.PokemonTcgCardResponse;
import ar.edu.utn.frc.tup.piii.external.CardMapper;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.services.impl.CardCacheServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CardCacheServiceTest {

  @Mock
  private CardRepository cardRepository;

  @Mock
  private PokemonTcgApiClient pokemonTcgApiClient;

  @Mock
  private CardMapper cardMapper;

  @InjectMocks
  private CardCacheServiceImpl cardCacheService;

  @BeforeEach
  void setup() {
    // initialize mocks if needed (Mockito with JUnit 5 and MockitoExtension handles this)
  }

  @Test
  void loadCardsFromApi_savesNewCards_whenNotInDb() {
    PokemonTcgCardResponse response = Mockito.mock(PokemonTcgCardResponse.class);
    when(pokemonTcgApiClient.getCardsBySet("xy1")).thenReturn(List.of(response));
    when(response.getId()).thenReturn("card-01");
    PokemonCard mapped = new PokemonCard();
    mapped.setApiId("card-01");
    when(cardMapper.toEntity(response)).thenReturn(mapped);
    when(cardRepository.existsByApiId("card-01")).thenReturn(false);
    when(cardRepository.save(any(Card.class))).thenReturn(mapped);

    cardCacheService.loadCardsFromApi("xy1");

    verify(cardRepository).save(any(Card.class));
  }

  @Test
  @DisplayName("loadCardsFromApi: skips duplicates when card already exists in DB")
  void loadCardsFromApi_skipsExistingCards_whenAlreadyInDb() {
    PokemonTcgCardResponse response = Mockito.mock(PokemonTcgCardResponse.class);
    when(pokemonTcgApiClient.getCardsBySet("xy1")).thenReturn(List.of(response));
    when(response.getId()).thenReturn("card-01");
    PokemonCard mapped = new PokemonCard();
    mapped.setApiId("card-01");
    lenient().when(cardRepository.existsByApiId(any()))
            .thenReturn(true);
    when(cardRepository.existsByApiId("card-01")).thenReturn(true);

    cardCacheService.loadCardsFromApi("xy1");

    verify(cardRepository, times(0)).save(any(Card.class));
  }

  @Test
  @DisplayName("loadCardsFromApi_handlesEmptyResponse_gracefully")
  void loadCardsFromApi_handlesEmptyResponse_gracefully() {
    when(pokemonTcgApiClient.getCardsBySet("xy1")).thenReturn(List.of());

    cardCacheService.loadCardsFromApi("xy1");

    verify(cardRepository, never()).save(any(Card.class));
  }
}
