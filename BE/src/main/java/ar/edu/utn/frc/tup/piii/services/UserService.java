package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.request.CreateUserRequest;
import ar.edu.utn.frc.tup.piii.dtos.request.UpdateUserRequest;
import ar.edu.utn.frc.tup.piii.dtos.response.UserDTO;
import ar.edu.utn.frc.tup.piii.entities.User;

import java.util.List;

/**
 * Contrato del servicio de jugadores — Member 2 (lucho).
 *
 * ┌─────────────────────────────────────────────────────────────────┐
 * │  INTEGRACIÓN OTROS MEMBERS                                      │
 * │                                                                 │
 * │  Member 4 (lucas — Match):                                     │
 * │    Inyectá UserService. Usá getEntityById(Long id) para         │
 * │    resolver el User al crear o unirse a una partida.            │
 * │                                                                 │
 * │  Member 6 (charli — JWT/login):                                │
 * │    Inyectá UserService. Usá getEntityByEmail(email) para        │
 * │    obtener la entidad con passwordHash y verificá con:          │
 * │    passwordEncoder.matches(rawPassword, user.getPasswordHash()) │
 * │    El PasswordEncoder bean está en configs/PasswordConfig.java  │
 * └─────────────────────────────────────────────────────────────────┘
 */
public interface UserService {

    UserDTO create(CreateUserRequest request);

    UserDTO findById(Long id);

    UserDTO findByUsername(String username);

    UserDTO findByEmail(String email);

    List<UserDTO> findAll();

    UserDTO update(Long id, UpdateUserRequest request);

    /** Soft delete: desactiva sin borrar datos ni mazos. */
    void deactivate(Long id);

    /** Hard delete: borra en cascada con sus mazos (ON DELETE CASCADE). */
    void delete(Long id);

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);

    /** Solo para uso interno entre services — no exponer en controllers. */
    User getEntityById(Long id);

    /**
     * Retorna entidad con passwordHash — para verificar login.
     * Usado por Member 6 (charli) al implementar JWT.
     */
    User getEntityByEmail(String email);
}

