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
import ar.edu.utn.frc.tup.piii.entities.Deck;
import ar.edu.utn.frc.tup.piii.entities.DeckCard;
import ar.edu.utn.frc.tup.piii.entities.Card;
import ar.edu.utn.frc.tup.piii.entities.PokemonCard;
import ar.edu.utn.frc.tup.piii.entities.EnergyCard;
import ar.edu.utn.frc.tup.piii.entities.TrainerCard;
import ar.edu.utn.frc.tup.piii.enums.PokemonStage;
import ar.edu.utn.frc.tup.piii.enums.TrainerSubtype;
import ar.edu.utn.frc.tup.piii.services.UserService;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Implementación de UserService — Member 2 (lucho).
 */
@Service
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final DeckRepository deckRepository;
    private final DeckCardRepository deckCardRepository;
    private final CardRepository cardRepository;

    public UserServiceImpl(UserRepository userRepository,
                           UserMapper userMapper,
                           PasswordEncoder passwordEncoder,
                           DeckRepository deckRepository,
                           DeckCardRepository deckCardRepository,
                           CardRepository cardRepository) {
        this.userRepository      = userRepository;
        this.userMapper          = userMapper;
        this.passwordEncoder     = passwordEncoder;
        this.deckRepository      = deckRepository;
        this.deckCardRepository  = deckCardRepository;
        this.cardRepository      = cardRepository;
    }

    // ── CREATE / REGISTRO ────────────────────────────────────────────

    @Override
    @Transactional
    public UserDTO create(CreateUserRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new IllegalArgumentException("El email '" + request.email() + "' ya está registrado.");
        }
        if (userRepository.existsByUsername(request.username())) {
            throw new IllegalArgumentException("El usuario '" + request.username() + "' ya está registrado.");
        }

        // Password hasheada con BCrypt antes de persistir — NUNCA en texto plano
        User user = new User(
                request.username(),
                request.email(),
                passwordEncoder.encode(request.password())
        );
        User savedUser = userRepository.save(user);
        createDefaultDeckForUser(savedUser);
        return userMapper.toDTO(savedUser);
    }

    private void createDefaultDeckForUser(User user) {
        List<Card> allCards = cardRepository.findAll();
        if (allCards.isEmpty()) {
            return; // No cards in database, skip default deck creation (useful in tests)
        }

        // Find Basic Pokemon
        List<Card> basicPokemons = allCards.stream()
                .filter(c -> c instanceof PokemonCard pc
                        && pc.getStage() == PokemonStage.BASIC)
                .toList();

        // Find Basic Energy
        List<Card> basicEnergies = allCards.stream()
                .filter(c -> c instanceof EnergyCard ec
                        && Boolean.TRUE.equals(ec.getIsBasic()))
                .toList();

        // Find Trainers (exclude Ace Spec)
        List<Card> trainers = allCards.stream()
                .filter(c -> c instanceof TrainerCard tc
                        && tc.getTrainerSubtype() != TrainerSubtype.ACE_SPEC)
                .toList();

        if (basicPokemons.isEmpty() || basicEnergies.isEmpty()) {
            return; // Can't form a valid deck, skip
        }

        // Create a default deck named "Base Deck"
        Deck deck = new Deck("Base Deck", "Default starter deck", user);
        deck.setValid(true);
        Deck savedDeck = deckRepository.save(deck);

        List<DeckCard> deckCards = new ArrayList<>();
        int currentCount = 0;

        // 1. Add basic pokemons (4 copies of each up to 16 cards)
        for (Card pokemon : basicPokemons) {
            if (currentCount >= 16) break;
            int qty = Math.min(4, 60 - currentCount);
            deckCards.add(savedDeck.addCard(pokemon, qty));
            currentCount += qty;
        }

        // 2. Add trainers (4 copies of each up to 16 cards)
        for (Card trainer : trainers) {
            if (currentCount >= 32) break;
            int qty = Math.min(4, 60 - currentCount);
            deckCards.add(savedDeck.addCard(trainer, qty));
            currentCount += qty;
        }

        // 3. Fill the rest with basic energies (no copy limit)
        Card energy = basicEnergies.get(0);
        if (currentCount < 60) {
            int qty = 60 - currentCount;
            deckCards.add(savedDeck.addCard(energy, qty));
            currentCount += qty;
        }

        deckCardRepository.saveAll(deckCards);
    }

    // ── READ ─────────────────────────────────────────────────────────

    @Override
    public UserDTO findById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
        if (!user.isActive()) throw new UserNotFoundException(id);
        return userMapper.toDTO(user);
    }

    @Override
    public UserDTO findByUsername(String username) {
        return userMapper.toDTO(
                userRepository.findByUsernameAndIsActiveTrue(username)
                        .orElseThrow(() -> new UserNotFoundException(username))
        );
    }

    @Override
    public UserDTO findByEmail(String email) {
        return userMapper.toDTO(
                userRepository.findByEmailAndIsActiveTrue(email)
                        .orElseThrow(() -> new UserNotFoundException(email))
        );
    }

    @Override
    public List<UserDTO> findAll() {
        return userRepository.findAllByIsActiveTrue()
                .stream()
                .map(userMapper::toDTO)
                .toList();
    }

    // ── UPDATE ───────────────────────────────────────────────────────

    @Override
    @Transactional
    public UserDTO update(Long id, UpdateUserRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));

        if (request.username() != null && !request.username().isBlank()) {
            user.setUsername(request.username());
        }
        if (request.email() != null && !request.email().isBlank()) {
            user.setEmail(request.email());
        }
        if (request.password() != null && !request.password().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(request.password()));
        }

        return userMapper.toDTO(userRepository.save(user));
    }

    // ── DELETE ───────────────────────────────────────────────────────

    @Override
    @Transactional
    public void deactivate(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
        user.setActive(false);
        userRepository.save(user);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (!userRepository.existsById(id)) throw new UserNotFoundException(id);
        userRepository.deleteById(id);
    }

    // ── HELPERS PARA OTROS MEMBERS ───────────────────────────────────

    @Override
    public boolean existsByEmail(String email) {
        return userRepository.existsByEmail(email);
    }

    @Override
    public boolean existsByUsername(String username) {
        return userRepository.existsByUsername(username);
    }

    @Override
    public User getEntityById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
    }

    @Override
    public User getEntityByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException(email));
    }
}

