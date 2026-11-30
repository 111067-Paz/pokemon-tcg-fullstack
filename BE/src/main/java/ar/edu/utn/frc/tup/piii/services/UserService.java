package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.request.CreateUserRequest;
import ar.edu.utn.frc.tup.piii.dtos.request.UpdateUserRequest;
import ar.edu.utn.frc.tup.piii.dtos.response.UserDTO;
import ar.edu.utn.frc.tup.piii.entities.User;

import java.util.List;

/**
 * Service contract for managing users.
 */
public interface UserService {

    UserDTO create(CreateUserRequest request);

    UserDTO findById(Long id);

    UserDTO findByUsername(String username);

    UserDTO findByEmail(String email);

    List<UserDTO> findAll();

    UserDTO update(Long id, UpdateUserRequest request);

    /** Soft delete: deactivates the user without removing their data or decks. */
    void deactivate(Long id);

    /** Hard delete: permanently deletes the user and cascades to their decks (ON DELETE CASCADE). */
    void delete(Long id);

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);

    /** Internal service helper; must not be exposed directly by controllers. */
    User getEntityById(Long id);

    /**
     * Returns the JPA user entity including its password hash for authentication checks.
     * Intended for internal use by authentication services.
     */
    User getEntityByEmail(String email);
}

