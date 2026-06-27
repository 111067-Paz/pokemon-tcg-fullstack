package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.request.AddCardRequest;
import ar.edu.utn.frc.tup.piii.dtos.request.DeckCardRequest;
import ar.edu.utn.frc.tup.piii.dtos.request.DeckRequest;
import ar.edu.utn.frc.tup.piii.dtos.response.DeckResponse;
import ar.edu.utn.frc.tup.piii.entities.Card;
import ar.edu.utn.frc.tup.piii.entities.Deck;
import ar.edu.utn.frc.tup.piii.entities.DeckCard;
import ar.edu.utn.frc.tup.piii.entities.User;
import ar.edu.utn.frc.tup.piii.exceptions.CardNotFoundException;
import ar.edu.utn.frc.tup.piii.exceptions.CardNotInDeckException;
import ar.edu.utn.frc.tup.piii.exceptions.DeckAccessDeniedException;
import ar.edu.utn.frc.tup.piii.exceptions.DeckNotFoundException;
import ar.edu.utn.frc.tup.piii.mappers.DeckMapper;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.DeckCardRepository;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.services.impl.DeckServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DeckServiceTest {

    @Mock
    private DeckRepository deckRepository;
    @Mock
    private DeckCardRepository deckCardRepository;
    @Mock
    private CardRepository cardRepository;
    @Mock
    private DeckMapper deckMapper;
    @Mock
    private UserService userService;

    @InjectMocks
    private DeckServiceImpl deckService;

    private User owner;
    private Deck deck;
    private Card card;
    private DeckResponse deckResponse;

    @BeforeEach
    void setUp() {
        owner = mock(User.class);
        lenient().when(owner.getId()).thenReturn(10L);

        deck = new Deck("My Deck", "Desc", owner);
        deck.setId(1L);

        card = mock(Card.class);
        lenient().when(card.getId()).thenReturn(UUID.randomUUID());
        lenient().when(card.getApiId()).thenReturn("xy1-1");

        deckResponse = new DeckResponse(1L, "My Deck", "Desc", 10L, "ownerName", 4, true, new ArrayList<>(), java.time.LocalDateTime.now(), java.time.LocalDateTime.now());
    }

    @Test
    void create_Success() {
        DeckRequest request = new DeckRequest("My Deck", "Desc", List.of(new DeckCardRequest("xy1-1", null, 4)));
        when(userService.getEntityById(10L)).thenReturn(owner);
        when(deckRepository.save(any(Deck.class))).thenReturn(deck);
        when(cardRepository.findByApiIdIn(anyList())).thenReturn(List.of(card));
        when(deckMapper.toResponse(deck)).thenReturn(deckResponse);

        DeckResponse result = deckService.create(10L, request);

        assertNotNull(result);
        verify(deckRepository).save(any(Deck.class));
        verify(deckCardRepository).saveAll(anyList());
    }

    @Test
    void create_CardNotFound_ThrowsException() {
        DeckRequest request = new DeckRequest("My Deck", "Desc", List.of(new DeckCardRequest("xy1-999", null, 4)));
        when(userService.getEntityById(10L)).thenReturn(owner);
        when(deckRepository.save(any(Deck.class))).thenReturn(deck);
        when(cardRepository.findByApiIdIn(anyList())).thenReturn(List.of());

        assertThrows(CardNotFoundException.class, () -> deckService.create(10L, request));
    }

    @Test
    void findById_Success() {
        when(deckRepository.findByIdWithCards(1L)).thenReturn(Optional.of(deck));
        when(deckMapper.toResponse(deck)).thenReturn(deckResponse);

        DeckResponse result = deckService.findById(1L);

        assertNotNull(result);
        assertEquals(1L, result.id());
    }

    @Test
    void findById_NotFound_ThrowsException() {
        when(deckRepository.findByIdWithCards(1L)).thenReturn(Optional.empty());

        assertThrows(DeckNotFoundException.class, () -> deckService.findById(1L));
    }

    @Test
    void findByIdForOwner_NotOwner_ThrowsException() {
        User otherOwner = mock(User.class);
        lenient().when(otherOwner.getId()).thenReturn(99L);
        deck.setOwner(otherOwner);
        when(deckRepository.findByIdWithCards(1L)).thenReturn(Optional.of(deck));

        assertThrows(DeckAccessDeniedException.class, () -> deckService.findByIdForOwner(1L, 10L));
    }

    @Test
    void update_Success() {
        DeckRequest request = new DeckRequest("New Name", "New Desc", List.of(new DeckCardRequest("xy1-1", null, 2)));
        when(deckRepository.findByIdWithCards(1L)).thenReturn(Optional.of(deck));
        when(cardRepository.findByApiIdIn(anyList())).thenReturn(List.of(card));
        when(deckRepository.save(deck)).thenReturn(deck);
        when(deckMapper.toResponse(deck)).thenReturn(deckResponse);

        DeckResponse result = deckService.update(1L, 10L, request);

        assertNotNull(result);
        assertFalse(deck.isValid()); // Should invalidate deck when cards change
        verify(deckRepository).save(deck);
    }

    @Test
    void addCard_ExistingCard_IncrementsQuantity() {
        AddCardRequest request = new AddCardRequest("xy1-1", null, 2);
        DeckCard existingCard = new DeckCard(deck, card, 1);
        when(deckRepository.findByIdWithCards(1L)).thenReturn(Optional.of(deck));
        when(deckCardRepository.findByDeckAndCard_ApiId(deck, "xy1-1")).thenReturn(Optional.of(existingCard));
        when(deckRepository.save(deck)).thenReturn(deck);
        when(deckMapper.toResponse(deck)).thenReturn(deckResponse);

        DeckResponse result = deckService.addCard(1L, 10L, request);

        assertEquals(3, existingCard.getQuantity());
        assertFalse(deck.isValid());
        verify(deckRepository).save(deck);
    }

    @Test
    void addCard_NewCard_CreatesDeckCard() {
        AddCardRequest request = new AddCardRequest("xy1-1", null, 2);
        when(deckRepository.findByIdWithCards(1L)).thenReturn(Optional.of(deck));
        when(deckCardRepository.findByDeckAndCard_ApiId(deck, "xy1-1")).thenReturn(Optional.empty());
        when(cardRepository.findByApiId("xy1-1")).thenReturn(Optional.of(card));
        when(deckRepository.save(deck)).thenReturn(deck);
        when(deckMapper.toResponse(deck)).thenReturn(deckResponse);

        DeckResponse result = deckService.addCard(1L, 10L, request);

        assertNotNull(result);
        verify(deckCardRepository).save(any(DeckCard.class));
    }

    @Test
    void removeCard_Success() {
        DeckCard existingCard = new DeckCard(deck, card, 2);
        deck.getCards().add(existingCard);
        when(deckRepository.findByIdWithCards(1L)).thenReturn(Optional.of(deck));
        when(deckCardRepository.findByDeckAndCard_ApiId(deck, "xy1-1")).thenReturn(Optional.of(existingCard));
        when(deckRepository.save(deck)).thenReturn(deck);
        when(deckMapper.toResponse(deck)).thenReturn(deckResponse);

        DeckResponse result = deckService.removeCard(1L, 10L, "xy1-1");

        assertNotNull(result);
        verify(deckCardRepository).delete(existingCard);
        assertFalse(deck.isValid());
    }

    @Test
    void removeCard_NotInDeck_ThrowsException() {
        when(deckRepository.findByIdWithCards(1L)).thenReturn(Optional.of(deck));
        when(deckCardRepository.findByDeckAndCard_ApiId(deck, "xy1-1")).thenReturn(Optional.empty());

        assertThrows(CardNotInDeckException.class, () -> deckService.removeCard(1L, 10L, "xy1-1"));
    }

    @Test
    void delete_Success() {
        when(deckRepository.findById(1L)).thenReturn(Optional.of(deck));

        deckService.delete(1L, 10L);

        verify(deckRepository).delete(deck);
    }

    @Test
    void markAsValid_Success() {
        when(deckRepository.findById(1L)).thenReturn(Optional.of(deck));

        deckService.markAsValid(1L, true);

        assertTrue(deck.isValid());
        verify(deckRepository).save(deck);
    }

    @Test
    void createDefaultDeckForUser_Success() {
        ar.edu.utn.frc.tup.piii.entities.PokemonCard pokemon = new ar.edu.utn.frc.tup.piii.entities.PokemonCard();
        pokemon.setStage(ar.edu.utn.frc.tup.piii.enums.PokemonStage.BASIC);
        pokemon.setName("Pikachu");

        ar.edu.utn.frc.tup.piii.entities.EnergyCard energy = new ar.edu.utn.frc.tup.piii.entities.EnergyCard();
        energy.setIsBasic(true);
        energy.setName("Lightning Energy");

        ar.edu.utn.frc.tup.piii.entities.TrainerCard trainer = new ar.edu.utn.frc.tup.piii.entities.TrainerCard();
        trainer.setTrainerSubtype(ar.edu.utn.frc.tup.piii.enums.TrainerSubtype.ITEM);
        trainer.setName("Switch");

        List<Card> mockCards = List.of(pokemon, energy, trainer);
        when(cardRepository.findAll()).thenReturn(mockCards);
        when(deckRepository.save(any(Deck.class))).thenReturn(deck);

        deckService.createDefaultDeckForUser(owner);

        verify(deckRepository).save(any(Deck.class));
        verify(deckCardRepository).saveAll(anyList());
    }
}
