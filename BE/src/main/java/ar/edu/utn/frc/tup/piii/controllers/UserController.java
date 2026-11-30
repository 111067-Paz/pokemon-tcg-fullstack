package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.request.CreateUserRequest;
import ar.edu.utn.frc.tup.piii.dtos.request.UpdateUserRequest;
import ar.edu.utn.frc.tup.piii.dtos.response.UserDTO;
import ar.edu.utn.frc.tup.piii.exceptions.UserAccessDeniedException;
import ar.edu.utn.frc.tup.piii.services.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST controller for player management with self-only mutation enforcement
 * and third-party email redaction on read endpoints.
 */
@RestController
@RequestMapping("/api/players")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public ResponseEntity<List<UserDTO>> getAll(@AuthenticationPrincipal UserDetails userDetails) {
        Long authenticatedUserId = resolveAuthenticatedUserId(userDetails);
        List<UserDTO> players = userService.findAll().stream()
                .map(player -> redactIfNotOwner(player, authenticatedUserId))
                .toList();
        return ResponseEntity.ok(players);
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserDTO> getById(@PathVariable Long id,
                                           @AuthenticationPrincipal UserDetails userDetails) {
        Long authenticatedUserId = resolveAuthenticatedUserId(userDetails);
        UserDTO player = userService.findById(id);
        return ResponseEntity.ok(redactIfNotOwner(player, authenticatedUserId));
    }

    @GetMapping("/username/{username}")
    public ResponseEntity<UserDTO> getByUsername(@PathVariable String username,
                                                 @AuthenticationPrincipal UserDetails userDetails) {
        Long authenticatedUserId = resolveAuthenticatedUserId(userDetails);
        UserDTO player = userService.findByUsername(username);
        return ResponseEntity.ok(redactIfNotOwner(player, authenticatedUserId));
    }

    @PostMapping
    public ResponseEntity<UserDTO> create(@Valid @RequestBody CreateUserRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<UserDTO> update(@PathVariable Long id,
                                          @AuthenticationPrincipal UserDetails userDetails,
                                          @Valid @RequestBody UpdateUserRequest request) {
        enforceOwnership(id, userDetails);
        return ResponseEntity.ok(userService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivate(@PathVariable Long id,
                                           @AuthenticationPrincipal UserDetails userDetails) {
        enforceOwnership(id, userDetails);
        userService.deactivate(id);
        return ResponseEntity.noContent().build();
    }

    private Long resolveAuthenticatedUserId(UserDetails userDetails) {
        if (userDetails == null) {
            throw new IllegalArgumentException("Authenticated user is required to access player profiles.");
        }
        UserDTO authenticatedUser = userService.findByEmail(userDetails.getUsername());
        return authenticatedUser.id();
    }

    private void enforceOwnership(Long targetUserId, UserDetails userDetails) {
        Long authenticatedUserId = resolveAuthenticatedUserId(userDetails);
        if (!authenticatedUserId.equals(targetUserId)) {
            throw new UserAccessDeniedException(targetUserId);
        }
    }

    private UserDTO redactIfNotOwner(UserDTO player, Long authenticatedUserId) {
        if (authenticatedUserId.equals(player.id())) {
            return player;
        }
        return new UserDTO(player.id(), player.username(), null, player.isActive(), player.createdAt());
    }
}
