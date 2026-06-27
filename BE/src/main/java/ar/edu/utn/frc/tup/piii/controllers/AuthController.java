package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.request.CreateUserRequest;
import ar.edu.utn.frc.tup.piii.dtos.request.LoginRequest;
import ar.edu.utn.frc.tup.piii.dtos.response.AuthResponse;
import ar.edu.utn.frc.tup.piii.entities.User;
import ar.edu.utn.frc.tup.piii.security.JwtService;
import ar.edu.utn.frc.tup.piii.services.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService           userService;
    private final JwtService            jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthController(UserService userService,
                          JwtService jwtService,
                          AuthenticationManager authenticationManager) {
        this.userService           = userService;
        this.jwtService            = jwtService;
        this.authenticationManager = authenticationManager;
    }

    /**
     * POST /api/auth/register
     * Registra un jugador nuevo y devuelve un JWT listo para usar.
     */
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody CreateUserRequest request) {
        // Crea el usuario (hashea password internamente en UserServiceImpl)
        userService.create(request);

        // Recupera la entidad para armar la respuesta
        User user = userService.getEntityByEmail(request.email());

        String token = jwtService.generateToken(user.getEmail());

        return ResponseEntity.status(HttpStatus.CREATED).body(
                new AuthResponse(token, user.getId(), user.getUsername(), user.getEmail())
        );
    }

    /**
     * POST /api/auth/login
     * Verifica credenciales y devuelve un JWT.
     */
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        // Spring Security verifica email + password con BCrypt automáticamente
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );

        User user  = userService.getEntityByEmail(request.email());
        String token = jwtService.generateToken(user.getEmail());

        return ResponseEntity.ok(
                new AuthResponse(token, user.getId(), user.getUsername(), user.getEmail())
        );
    }
}
