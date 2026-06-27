package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.request.CreateUserRequest;
import ar.edu.utn.frc.tup.piii.dtos.request.UpdateUserRequest;
import ar.edu.utn.frc.tup.piii.dtos.response.UserDTO;
import ar.edu.utn.frc.tup.piii.entities.User;
import ar.edu.utn.frc.tup.piii.exceptions.UserNotFoundException;
import ar.edu.utn.frc.tup.piii.mappers.UserMapper;
import ar.edu.utn.frc.tup.piii.repositories.UserRepository;
import ar.edu.utn.frc.tup.piii.repositories.DeckRepository;
import ar.edu.utn.frc.tup.piii.repositories.DeckCardRepository;
import ar.edu.utn.frc.tup.piii.repositories.CardRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private UserMapper userMapper;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private DeckRepository deckRepository;
    @Mock
    private DeckCardRepository deckCardRepository;
    @Mock
    private CardRepository cardRepository;

    @InjectMocks
    private UserServiceImpl userService;

    private User user;
    private UserDTO userDTO;

    @BeforeEach
    void setUp() {
        user = new User("testuser", "test@example.com", "encodedPass");
        setField(user, "id", 1L);
        user.setActive(true);
        userDTO = mock(UserDTO.class);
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
    void create_shouldEncodePasswordAndSave() {
        when(passwordEncoder.encode("rawPass")).thenReturn("encodedPass");
        when(userRepository.save(any(User.class))).thenReturn(user);
        when(userMapper.toDTO(user)).thenReturn(userDTO);

        CreateUserRequest request = new CreateUserRequest("testuser", "test@example.com", "rawPass");
        UserDTO result = userService.create(request);

        assertEquals(userDTO, result);
        verify(passwordEncoder).encode("rawPass");
        verify(userRepository).save(any(User.class));
        verify(userMapper).toDTO(user);
    }

    @Test
    void create_shouldThrowWhenEmailAlreadyExists() {
        when(userRepository.existsByEmail("test@example.com")).thenReturn(true);
        CreateUserRequest request = new CreateUserRequest("testuser", "test@example.com", "rawPass");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> userService.create(request));
        assertEquals("El email 'test@example.com' ya está registrado.", exception.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    void create_shouldThrowWhenUsernameAlreadyExists() {
        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(userRepository.existsByUsername("testuser")).thenReturn(true);
        CreateUserRequest request = new CreateUserRequest("testuser", "test@example.com", "rawPass");

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> userService.create(request));
        assertEquals("El usuario 'testuser' ya está registrado.", exception.getMessage());
        verify(userRepository, never()).save(any());
    }

    @Test
    void findById_shouldReturnUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userMapper.toDTO(user)).thenReturn(userDTO);

        UserDTO result = userService.findById(1L);

        assertEquals(userDTO, result);
    }

    @Test
    void findById_shouldThrowWhenNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> userService.findById(99L));
    }

    @Test
    void findById_shouldThrowWhenInactive() {
        user.setActive(false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        assertThrows(UserNotFoundException.class, () -> userService.findById(1L));
    }

    @Test
    void findByUsername_shouldReturnUser() {
        when(userRepository.findByUsernameAndIsActiveTrue("testuser")).thenReturn(Optional.of(user));
        when(userMapper.toDTO(user)).thenReturn(userDTO);

        UserDTO result = userService.findByUsername("testuser");

        assertEquals(userDTO, result);
    }

    @Test
    void findByUsername_shouldThrowWhenNotFound() {
        when(userRepository.findByUsernameAndIsActiveTrue("unknown")).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> userService.findByUsername("unknown"));
    }

    @Test
    void findByEmail_shouldReturnUser() {
        when(userRepository.findByEmailAndIsActiveTrue("test@example.com")).thenReturn(Optional.of(user));
        when(userMapper.toDTO(user)).thenReturn(userDTO);

        UserDTO result = userService.findByEmail("test@example.com");

        assertEquals(userDTO, result);
    }

    @Test
    void findByEmail_shouldThrowWhenNotFound() {
        when(userRepository.findByEmailAndIsActiveTrue("unknown@test.com")).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> userService.findByEmail("unknown@test.com"));
    }

    @Test
    void findAll_shouldReturnAllActive() {
        when(userRepository.findAllByIsActiveTrue()).thenReturn(List.of(user));
        when(userMapper.toDTO(user)).thenReturn(userDTO);

        List<UserDTO> result = userService.findAll();

        assertEquals(1, result.size());
    }

    @Test
    void update_shouldModifyFields() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenReturn(user);
        when(userMapper.toDTO(user)).thenReturn(userDTO);

        UpdateUserRequest request = new UpdateUserRequest("newuser", "new@test.com", "newPass");
        when(passwordEncoder.encode("newPass")).thenReturn("newEncoded");

        userService.update(1L, request);

        assertEquals("newuser", user.getUsername());
        assertEquals("new@test.com", user.getEmail());
        assertEquals("newEncoded", user.getPasswordHash());
    }

    @Test
    void update_shouldSkipNullFields() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenReturn(user);
        when(userMapper.toDTO(user)).thenReturn(userDTO);

        UpdateUserRequest request = new UpdateUserRequest(null, null, null);
        userService.update(1L, request);

        assertEquals("testuser", user.getUsername());
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void deactivate_shouldSetActiveFalse() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenReturn(user);

        userService.deactivate(1L);

        assertFalse(user.isActive());
    }

    @Test
    void delete_shouldDeleteUser() {
        when(userRepository.existsById(1L)).thenReturn(true);

        userService.delete(1L);

        verify(userRepository).deleteById(1L);
    }

    @Test
    void delete_shouldThrowWhenNotFound() {
        when(userRepository.existsById(99L)).thenReturn(false);

        assertThrows(UserNotFoundException.class, () -> userService.delete(99L));
    }

    @Test
    void existsByEmail_shouldReturnTrue() {
        when(userRepository.existsByEmail("test@example.com")).thenReturn(true);

        assertTrue(userService.existsByEmail("test@example.com"));
    }

    @Test
    void existsByUsername_shouldReturnTrue() {
        when(userRepository.existsByUsername("testuser")).thenReturn(true);

        assertTrue(userService.existsByUsername("testuser"));
    }

    @Test
    void getEntityById_shouldReturnUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        User result = userService.getEntityById(1L);

        assertEquals(user, result);
    }

    @Test
    void getEntityById_shouldThrowWhenNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> userService.getEntityById(99L));
    }

    @Test
    void getEntityByEmail_shouldReturnUser() {
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(user));

        User result = userService.getEntityByEmail("test@example.com");

        assertEquals(user, result);
    }

    @Test
    void getEntityByEmail_shouldThrowWhenNotFound() {
        when(userRepository.findByEmail("unknown@test.com")).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class, () -> userService.getEntityByEmail("unknown@test.com"));
    }

    @Test
    void create_shouldCreateDefaultDeckWhenCardsExist() {
        // Arrange
        ar.edu.utn.frc.tup.piii.entities.PokemonCard pokemon = new ar.edu.utn.frc.tup.piii.entities.PokemonCard();
        pokemon.setStage(ar.edu.utn.frc.tup.piii.enums.PokemonStage.BASIC);
        pokemon.setName("Pikachu");

        ar.edu.utn.frc.tup.piii.entities.EnergyCard energy = new ar.edu.utn.frc.tup.piii.entities.EnergyCard();
        energy.setIsBasic(true);
        energy.setName("Lightning Energy");

        ar.edu.utn.frc.tup.piii.entities.TrainerCard trainer = new ar.edu.utn.frc.tup.piii.entities.TrainerCard();
        trainer.setTrainerSubtype(ar.edu.utn.frc.tup.piii.enums.TrainerSubtype.ITEM);
        trainer.setName("Switch");

        List<ar.edu.utn.frc.tup.piii.entities.Card> mockCards = List.of(pokemon, energy, trainer);
        when(cardRepository.findAll()).thenReturn(mockCards);

        when(passwordEncoder.encode("rawPass")).thenReturn("encodedPass");
        when(userRepository.save(any(User.class))).thenReturn(user);
        when(userMapper.toDTO(user)).thenReturn(userDTO);

        ar.edu.utn.frc.tup.piii.entities.Deck mockDeck = new ar.edu.utn.frc.tup.piii.entities.Deck("Base Deck", "Default starter deck", user);
        when(deckRepository.save(any(ar.edu.utn.frc.tup.piii.entities.Deck.class))).thenReturn(mockDeck);

        CreateUserRequest request = new CreateUserRequest("testuser", "test@example.com", "rawPass");

        // Act
        UserDTO result = userService.create(request);

        // Assert
        assertEquals(userDTO, result);
        verify(deckRepository).save(any(ar.edu.utn.frc.tup.piii.entities.Deck.class));
        verify(deckCardRepository).saveAll(anyList());
    }
}
