package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.card.CardDTO;
import ar.edu.utn.frc.tup.piii.dtos.card.CardSearchRequest;
import ar.edu.utn.frc.tup.piii.entities.PokemonCard;
import ar.edu.utn.frc.tup.piii.external.PokemonTcgApiClient;
import ar.edu.utn.frc.tup.piii.mappers.CardDtoMapper;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Integration test to verify Spring Cache behavior on CardCacheService operations.
 */
@SpringBootTest
class CardCacheIntegrationTest {

    @Autowired
    private CardCacheService cardCacheService;

    @Autowired
    private CacheManager cacheManager;

    @MockitoBean
    private CardRepository cardRepository;

    @MockitoBean
    private PokemonTcgApiClient pokemonTcgApiClient;

    @MockitoBean
    private CardDtoMapper cardDtoMapper;

    private static final UUID CARD_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        // Clear caches manually before each test to ensure test isolation
        if (cacheManager.getCache("cards") != null) {
            cacheManager.getCache("cards").clear();
        }
        if (cacheManager.getCache("cardsList") != null) {
            cacheManager.getCache("cardsList").clear();
        }
    }

    @Test
    @DisplayName("findById: should cache return value and evict on loadCardsFromApi")
    void findById_shouldCacheAndEvict() {
        // GIVEN
        PokemonCard card = new PokemonCard();
        card.setId(CARD_ID);
        CardDTO dto = new CardDTO();
        dto.setId(CARD_ID);
        dto.setName("Cacheable Pikachu");

        when(cardRepository.findById(CARD_ID)).thenReturn(Optional.of(card));
        when(cardDtoMapper.toDTO(card)).thenReturn(dto);

        // WHEN: Call 1 - should hit repository
        CardDTO firstCall = cardCacheService.findById(CARD_ID);
        assertNotNull(firstCall);
        assertEquals("Cacheable Pikachu", firstCall.getName());

        // Call 2 - should be resolved from cache, not repository
        CardDTO secondCall = cardCacheService.findById(CARD_ID);
        assertNotNull(secondCall);
        assertEquals("Cacheable Pikachu", secondCall.getName());

        // THEN: Verify repository findById was only called once
        verify(cardRepository, times(1)).findById(CARD_ID);

        // Verify cache entry in cacheManager
        assertNotNull(cacheManager.getCache("cards"));
        assertNotNull(cacheManager.getCache("cards").get(CARD_ID));

        // WHEN: Call evicting method loadCardsFromApi
        when(pokemonTcgApiClient.getCardsBySet("xy1")).thenReturn(Collections.emptyList());
        cardCacheService.loadCardsFromApi("xy1");

        // THEN: Cache should be evicted (empty)
        assertNull(cacheManager.getCache("cards").get(CARD_ID));

        // WHEN: Call 3 - should hit repository again after eviction
        CardDTO thirdCall = cardCacheService.findById(CARD_ID);
        assertNotNull(thirdCall);
        verify(cardRepository, times(2)).findById(CARD_ID);
    }

    @Test
    @DisplayName("findAll: should cache return list and evict on loadCardsFromApi")
    void findAll_shouldCacheAndEvict() {
        // GIVEN
        CardSearchRequest request = CardSearchRequest.builder().setCode("xy1").build();
        when(cardRepository.findAll(any(Specification.class))).thenReturn(Collections.emptyList());
        when(cardDtoMapper.toDTOList(any())).thenReturn(Collections.singletonList(new CardDTO()));

        // WHEN: Call 1 - should execute logic and cache
        List<CardDTO> firstCall = cardCacheService.findAll(request);
        assertFalse(firstCall.isEmpty());

        // Call 2 - should serve from cache
        List<CardDTO> secondCall = cardCacheService.findAll(request);
        assertFalse(secondCall.isEmpty());

        // THEN: Repository/Mapper should be called only once
        verify(cardDtoMapper, times(1)).toDTOList(any());

        // WHEN: Evict
        when(pokemonTcgApiClient.getCardsBySet("xy1")).thenReturn(Collections.emptyList());
        cardCacheService.loadCardsFromApi("xy1");

        // THEN: Call 3 - should execute logic again
        List<CardDTO> thirdCall = cardCacheService.findAll(request);
        assertFalse(thirdCall.isEmpty());
        verify(cardDtoMapper, times(2)).toDTOList(any());
    }
}
