package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.request.AddCardRequest;
import ar.edu.utn.frc.tup.piii.dtos.request.DeckCardRequest;
import ar.edu.utn.frc.tup.piii.dtos.request.DeckRequest;
import ar.edu.utn.frc.tup.piii.dtos.response.DeckResponse;
import ar.edu.utn.frc.tup.piii.dtos.response.DeckSummaryDTO;
import ar.edu.utn.frc.tup.piii.entities.Deck;
import ar.edu.utn.frc.tup.piii.entities.DeckCard;
import ar.edu.utn.frc.tup.piii.entities.User;
import ar.edu.utn.frc.tup.piii.exceptions.CardNotInDeckException;
import ar.edu.utn.frc.tup.piii.exceptions.DeckAccessDeniedException;
import ar.edu.utn.frc.tup.piii.exceptions.DeckNotFoundException;
import ar.edu.utn.frc.tup.piii.mapper.DeckMapper;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import ar.edu.utn.frc.tup.piii.repositories.DeckCardRepository;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.services.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DeckServiceImplTest {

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
    private DeckCard deckCard;
    private DeckResponse mockResponse;
    private DeckSummaryDTO mockSummary;

    @BeforeEach
    void setUp() {
        owner = new User("owner", "owner@test.com", "pass");
        setField(owner, "id", 1L);
        deck = new Deck("Test Deck", "Description", owner);
        setField(deck, "id", 10L);
        deckCard = new DeckCard(deck, "xy1-1", "Pikachu", 4);
        setField(deckCard, "id", 100L);
        deck.getCards().add(deckCard);
        mockResponse = mock(DeckResponse.class);
        mockSummary = mock(DeckSummaryDTO.class);
    }

    private void setField(Object target, String fieldName, Object value) {
        try {
            var field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void create_shouldSaveDeckWithCards() {
        when(userService.getEntityById(1L)).thenReturn(owner);
        when(deckRepository.save(any(Deck.class))).thenAnswer(i -> i.getArgument(0));
        when(deckCardRepository.save(any(DeckCard.class))).thenAnswer(i -> i.getArgument(0));
        when(deckMapper.toResponse(any())).thenReturn(mockResponse);

        DeckRequest request = new DeckRequest("New Deck", "Desc",
                List.of(new DeckCardRequest("xy1-1", "Pikachu", 4)));
        DeckResponse result = deckService.create(1L, request);

        assertNotNull(result);
        verify(deckRepository).save(any(Deck.class));
        verify(deckCardRepository, atLeastOnce()).save(any(DeckCard.class));
        verify(deckMapper).toResponse(any());
    }

    @Test
    void create_shouldSaveDeckWithoutCards() {
        when(userService.getEntityById(1L)).thenReturn(owner);
        when(deckRepository.save(any(Deck.class))).thenAnswer(i -> i.getArgument(0));
        when(deckMapper.toResponse(any())).thenReturn(mockResponse);

        DeckRequest request = new DeckRequest("New Deck", "Desc", null);
        DeckResponse result = deckService.create(1L, request);

        assertNotNull(result);
        verify(deckRepository).save(any(Deck.class));
        verify(deckMapper).toResponse(any());
    }

    @Test
    void findById_shouldReturnDeck() {
        when(deckRepository.findByIdWithCards(10L)).thenReturn(Optional.of(deck));
        when(deckMapper.toResponse(deck)).thenReturn(mockResponse);

        DeckResponse result = deckService.findById(10L);

        assertEquals(mockResponse, result);
        verify(deckRepository).findByIdWithCards(10L);
    }

    @Test
    void findById_shouldThrowWhenNotFound() {
        when(deckRepository.findByIdWithCards(99L)).thenReturn(Optional.empty());

        assertThrows(DeckNotFoundException.class, () -> deckService.findById(99L));
    }

    @Test
    void findByIdForOwner_shouldReturnDeck() {
        when(deckRepository.findByIdWithCards(10L)).thenReturn(Optional.of(deck));
        when(deckMapper.toResponse(deck)).thenReturn(mockResponse);

        DeckResponse result = deckService.findByIdForOwner(10L, 1L);

        assertEquals(mockResponse, result);
    }

    @Test
    void findByIdForOwner_shouldThrowWhenWrongOwner() {
        when(deckRepository.findByIdWithCards(10L)).thenReturn(Optional.of(deck));

        assertThrows(DeckAccessDeniedException.class, () -> deckService.findByIdForOwner(10L, 2L));
    }

    @Test
    void findAllByOwner_shouldReturnList() {
        when(userService.getEntityById(1L)).thenReturn(owner);
        when(deckRepository.findByOwner(owner)).thenReturn(List.of(deck));
        when(deckMapper.toSummary(deck)).thenReturn(mockSummary);

        List<DeckSummaryDTO> result = deckService.findAllByOwner(1L);

        assertEquals(1, result.size());
        assertEquals(mockSummary, result.get(0));
    }

    @Test
    void findValidDecksByOwner_shouldReturnList() {
        when(userService.getEntityById(1L)).thenReturn(owner);
        when(deckRepository.findByOwnerAndIsValidTrue(owner)).thenReturn(List.of(deck));
        when(deckMapper.toSummary(deck)).thenReturn(mockSummary);

        List<DeckSummaryDTO> result = deckService.findValidDecksByOwner(1L);

        assertEquals(1, result.size());
    }

    @Test
    void update_shouldModifyDeck() {
        when(deckRepository.findByIdWithCards(10L)).thenReturn(Optional.of(deck));
        when(deckCardRepository.save(any(DeckCard.class))).thenAnswer(i -> i.getArgument(0));
        when(deckRepository.save(any(Deck.class))).thenAnswer(i -> i.getArgument(0));
        when(deckMapper.toResponse(any())).thenReturn(mockResponse);

        DeckRequest request = new DeckRequest("Updated Name", "Updated Desc",
                List.of(new DeckCardRequest("xy1-2", "Charmander", 2)));
        DeckResponse result = deckService.update(10L, 1L, request);

        assertNotNull(result);
        assertEquals("Updated Name", deck.getName());
        verify(deckCardRepository).deleteAllByDeck(deck);
        verify(deckRepository).save(deck);
    }

    @Test
    void update_shouldThrowWhenWrongOwner() {
        when(deckRepository.findByIdWithCards(10L)).thenReturn(Optional.of(deck));

        DeckRequest request = new DeckRequest("Name", "Desc", List.of());
        assertThrows(DeckAccessDeniedException.class, () -> deckService.update(10L, 2L, request));
    }

    @Test
    void addCard_shouldAddNewCard() {
        when(deckRepository.findByIdWithCards(10L)).thenReturn(Optional.of(deck));
        when(deckCardRepository.findByDeckAndCardApiId(deck, "xy1-2")).thenReturn(Optional.empty());
        when(deckCardRepository.save(any(DeckCard.class))).thenAnswer(i -> i.getArgument(0));
        when(deckRepository.save(any(Deck.class))).thenAnswer(i -> i.getArgument(0));
        when(deckMapper.toResponse(any())).thenReturn(mockResponse);

        AddCardRequest request = new AddCardRequest("xy1-2", "Charmander", 2);
        DeckResponse result = deckService.addCard(10L, 1L, request);

        assertNotNull(result);
        verify(deckCardRepository).save(any(DeckCard.class));
    }

    @Test
    void addCard_shouldUpdateExistingCard() {
        when(deckRepository.findByIdWithCards(10L)).thenReturn(Optional.of(deck));
        when(deckCardRepository.findByDeckAndCardApiId(deck, "xy1-1")).thenReturn(Optional.of(deckCard));
        when(deckRepository.save(any(Deck.class))).thenAnswer(i -> i.getArgument(0));
        when(deckMapper.toResponse(any())).thenReturn(mockResponse);

        AddCardRequest request = new AddCardRequest("xy1-1", "Pikachu", 2);
        deckService.addCard(10L, 1L, request);

        assertEquals(6, deckCard.getQuantity());
        verify(deckCardRepository, never()).save(any(DeckCard.class));
    }

    @Test
    void addCard_shouldThrowWhenWrongOwner() {
        when(deckRepository.findByIdWithCards(10L)).thenReturn(Optional.of(deck));

        AddCardRequest request = new AddCardRequest("xy1-1", "Pikachu", 1);
        assertThrows(DeckAccessDeniedException.class, () -> deckService.addCard(10L, 2L, request));
    }

    @Test
    void removeCard_shouldRemoveExistingCard() {
        when(deckRepository.findByIdWithCards(10L)).thenReturn(Optional.of(deck));
        when(deckCardRepository.findByDeckAndCardApiId(deck, "xy1-1")).thenReturn(Optional.of(deckCard));
        when(deckRepository.save(any(Deck.class))).thenAnswer(i -> i.getArgument(0));
        when(deckMapper.toResponse(any())).thenReturn(mockResponse);

        DeckResponse result = deckService.removeCard(10L, 1L, "xy1-1");

        assertNotNull(result);
        verify(deckCardRepository).delete(deckCard);
    }

    @Test
    void removeCard_shouldThrowWhenCardNotFound() {
        when(deckRepository.findByIdWithCards(10L)).thenReturn(Optional.of(deck));
        when(deckCardRepository.findByDeckAndCardApiId(deck, "nonexistent")).thenReturn(Optional.empty());

        assertThrows(CardNotInDeckException.class, () -> deckService.removeCard(10L, 1L, "nonexistent"));
    }

    @Test
    void delete_shouldDeleteDeck() {
        when(deckRepository.findById(10L)).thenReturn(Optional.of(deck));

        deckService.delete(10L, 1L);

        verify(deckRepository).delete(deck);
    }

    @Test
    void delete_shouldThrowWhenNotFound() {
        when(deckRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(DeckNotFoundException.class, () -> deckService.delete(99L, 1L));
    }

    @Test
    void delete_shouldThrowWhenWrongOwner() {
        when(deckRepository.findById(10L)).thenReturn(Optional.of(deck));

        assertThrows(DeckAccessDeniedException.class, () -> deckService.delete(10L, 2L));
    }

    @Test
    void markAsValid_shouldUpdateFlag() {
        when(deckRepository.findById(10L)).thenReturn(Optional.of(deck));
        when(deckRepository.save(any(Deck.class))).thenAnswer(i -> i.getArgument(0));

        deckService.markAsValid(10L, true);

        assertTrue(deck.isValid());
        verify(deckRepository).save(deck);
    }

    @Test
    void markAsValid_shouldThrowWhenNotFound() {
        when(deckRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(DeckNotFoundException.class, () -> deckService.markAsValid(99L, true));
    }

    @Test
    void getEntityById_shouldReturnDeck() {
        when(deckRepository.findByIdWithCards(10L)).thenReturn(Optional.of(deck));

        Deck result = deckService.getEntityById(10L);

        assertEquals(deck, result);
    }

    @Test
    void getEntityById_shouldThrowWhenNotFound() {
        when(deckRepository.findByIdWithCards(99L)).thenReturn(Optional.empty());

        assertThrows(DeckNotFoundException.class, () -> deckService.getEntityById(99L));
    }

    @Test
    void getDeckOrThrow_privateMethod_shouldReturnDeck() throws Exception {
        when(deckRepository.findByIdWithCards(10L)).thenReturn(Optional.of(deck));

        Method method = DeckServiceImpl.class.getDeclaredMethod("getDeckOrThrow", Long.class);
        method.setAccessible(true);
        Deck result = (Deck) method.invoke(deckService, 10L);

        assertEquals(deck, result);
    }

    @Test
    void getDeckOrThrow_privateMethod_shouldThrowWhenNotFound() {
        when(deckRepository.findByIdWithCards(99L)).thenReturn(Optional.empty());

        try {
            Method method = DeckServiceImpl.class.getDeclaredMethod("getDeckOrThrow", Long.class);
            method.setAccessible(true);
            method.invoke(deckService, 99L);
            fail("Should have thrown");
        } catch (InvocationTargetException e) {
            assertInstanceOf(DeckNotFoundException.class, e.getCause());
        } catch (Exception e) {
            fail("Unexpected exception: " + e);
        }
    }

    @Test
    void verifyOwnership_privateMethod_shouldThrowWhenNotOwner() throws Exception {
        Method method = DeckServiceImpl.class.getDeclaredMethod("verifyOwnership", Deck.class, Long.class);
        method.setAccessible(true);

        assertThrows(InvocationTargetException.class, () -> method.invoke(deckService, deck, 2L));
    }

    @Test
    void verifyOwnership_privateMethod_shouldPassWhenOwner() throws Exception {
        Method method = DeckServiceImpl.class.getDeclaredMethod("verifyOwnership", Deck.class, Long.class);
        method.setAccessible(true);

        method.invoke(deckService, deck, 1L);
    }
}
