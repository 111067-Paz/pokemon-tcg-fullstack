package ar.edu.utn.frc.tup.piii.services.impl;

import ar.edu.utn.frc.tup.piii.dtos.request.CreateUserRequest;
import ar.edu.utn.frc.tup.piii.dtos.request.UpdateUserRequest;
import ar.edu.utn.frc.tup.piii.dtos.response.UserDTO;
import ar.edu.utn.frc.tup.piii.entities.User;
import ar.edu.utn.frc.tup.piii.exceptions.UserNotFoundException;
import ar.edu.utn.frc.tup.piii.mappers.UserMapper;
import ar.edu.utn.frc.tup.piii.repositories.UserRepository;
import ar.edu.utn.frc.tup.piii.services.DeckService;
import ar.edu.utn.frc.tup.piii.services.UserService;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Default implementation of {@link UserService}.
 */
@Service
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final DeckService deckService;

    public UserServiceImpl(UserRepository userRepository,
                           UserMapper userMapper,
                           PasswordEncoder passwordEncoder,
                           DeckService deckService) {
        this.userRepository  = userRepository;
        this.userMapper      = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.deckService     = deckService;
    }

    // ── CREATE / REGISTRATION ────────────────────────────────────────

    @Override
    @Transactional
    public UserDTO create(CreateUserRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new IllegalArgumentException("El email '" + request.email() + "' ya está registrado.");
        }
        if (userRepository.existsByUsername(request.username())) {
            throw new IllegalArgumentException("El usuario '" + request.username() + "' ya está registrado.");
        }

        // Password is hashed with BCrypt before persistence; never store plaintext passwords
        User user = new User(
                request.username(),
                request.email(),
                passwordEncoder.encode(request.password())
        );
        User savedUser = userRepository.save(user);
        deckService.createDefaultDeckForUser(savedUser);
        return userMapper.toDTO(savedUser);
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

    // ── INTERNAL SERVICE HELPERS ─────────────────────────────────────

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

