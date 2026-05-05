package ar.edu.utn.frc.tup.piii.services;

import ar.edu.utn.frc.tup.piii.dtos.request.CreateUserRequest;
import ar.edu.utn.frc.tup.piii.dtos.request.UpdateUserRequest;
import ar.edu.utn.frc.tup.piii.dtos.response.UserDTO;
import ar.edu.utn.frc.tup.piii.entities.User;

import java.util.List;

/**
 * Contrato del servicio de usuarios — Member 2 (lucho).
 *
 * ┌─────────────────────────────────────────────────────────────────┐
 * │  NOTA PARA OTROS MEMBERS                                        │
 * │                                                                 │
 * │  Member 4 (lucas — Match): inyectá esta interfaz,              │
 * │  usá getEntityById(Long id) para resolver el User.             │
 * │                                                                 │
 * │  Member 6 (charli — JWT): inyectá esta interfaz,               │
 * │  usá getEntityByEmail(email) para verificar credenciales.      │
 * │  El PasswordEncoder está en configs/PasswordConfig.java         │
 * └─────────────────────────────────────────────────────────────────┘
 */
public interface UserService {

    UserDTO create(CreateUserRequest request);

    UserDTO findById(Long id);

    UserDTO findByUsername(String username);

    UserDTO findByEmail(String email);

    List<UserDTO> findAll();

    UserDTO update(Long id, UpdateUserRequest request);

    void deactivate(Long id);

    void delete(Long id);

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);

    /**
     * Retorna la entidad JPA — solo para uso interno entre services.
     * Usado por: Member 4 (Match), Member 3 (DeckValidator).
     */
    User getEntityById(Long id);

    /**
     * Retorna la entidad con passwordHash.
     * Usado por: Member 6 (charli) para verificar login con BCrypt.
     */
    User getEntityByEmail(String email);
}

