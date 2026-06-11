package ar.edu.utn.frc.tup.piii.dtos.response;

/**
 * Respuesta de login y registro exitoso.
 * Contiene el JWT que el cliente debe enviar en el header:
 * Authorization: Bearer {token}
 *
 * ┌─────────────────────────────────────────────────────────────────┐
 * │  INTEGRACIÓN OTROS MEMBERS                                      │
 * │                                                                 │
 * │  Todos los endpoints protegidos esperan el header:             │
 * │    Authorization: Bearer {token}                               │
 * │                                                                 │
 * │  Member 4 (lucas — Match): tus endpoints /api/matches/**       │
 * │  quedan protegidos automáticamente por SecurityConfig.         │
 * │                                                                 │
 * │  Member 6 (charli — WebSocket): para autenticar el WS,        │
 * │  el cliente envía el token en el header STOMP CONNECT.         │
 * │  Ver WebSocketAuthInterceptor — podés crearlo en tu módulo     │
 * │  inyectando JwtService de este paquete.                        │
 * └─────────────────────────────────────────────────────────────────┘
 */
public record AuthResponse(
        String token,
        Long userId,
        String username,
        String email
) {}
