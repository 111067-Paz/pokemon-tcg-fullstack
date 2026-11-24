package ar.edu.utn.frc.tup.piii.controllers;


import ar.edu.utn.frc.tup.piii.dtos.request.CreateUserRequest;
import ar.edu.utn.frc.tup.piii.dtos.request.UpdateUserRequest;
import ar.edu.utn.frc.tup.piii.dtos.response.UserDTO;
import ar.edu.utn.frc.tup.piii.services.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Gestión de jugadores — Member 2 (lucho).
 * Base path: /api/players
 *
 * ┌─────────────────────────────────────────────────────────────────┐
 * │  NOTA PARA MEMBER 6 (charli — JWT):                            │
 * │  El login va en un AuthController separado (/api/auth/login).  │
 * │  No modificar este controller. Inyectá UserService en tu        │
 * │  AuthService y usá getEntityByEmail() para verificar creds.    │
 * └─────────────────────────────────────────────────────────────────┘
 */
@RestController
@RequestMapping("/api/players")
public class UserController {

    private final UserService userService;

    // Inyecta la INTERFAZ — Spring resuelve UserServiceImpl automáticamente
    public UserController(UserService userService) {
        this.userService = userService;
    }

    // ── GET /api/players ─────────────────────────────────────────────
    @GetMapping
    public ResponseEntity<List<UserDTO>> getAll() {
        return ResponseEntity.ok(userService.findAll());
    }

    // ── GET /api/players/{id} ────────────────────────────────────────
    @GetMapping("/{id}")
    public ResponseEntity<UserDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(userService.findById(id));
    }

    // ── GET /api/players/username/{username} ─────────────────────────
    @GetMapping("/username/{username}")
    public ResponseEntity<UserDTO> getByUsername(@PathVariable String username) {
        return ResponseEntity.ok(userService.findByUsername(username));
    }

    // ── POST /api/players — registro público de jugadores ───────────
    // Este ES el endpoint de registro. La password se hashea con BCrypt
    // en UserServiceImpl antes de persistirse — ver configs/PasswordConfig.java.
    @PostMapping
    public ResponseEntity<UserDTO> create(@Valid @RequestBody CreateUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.create(request));
    }

    // ── PUT /api/players/{id} ────────────────────────────────────────
    @PutMapping("/{id}")
    public ResponseEntity<UserDTO> update(@PathVariable Long id,
                                          @Valid @RequestBody UpdateUserRequest request) {
        return ResponseEntity.ok(userService.update(id, request));
    }

    // ── DELETE /api/players/{id} — soft delete ───────────────────────
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        userService.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
