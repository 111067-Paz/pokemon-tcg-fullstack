package ar.edu.utn.frc.tup.piii.websocket;

import ar.edu.utn.frc.tup.piii.entities.User;
import ar.edu.utn.frc.tup.piii.security.JwtService;
import ar.edu.utn.frc.tup.piii.services.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;

import java.security.Principal;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * STOMP channel interceptor that validates JWT tokens during CONNECT
 * and enforces per-player authorization on private match queues during SUBSCRIBE (RNF-05).
 */
@Slf4j
@Component
public class WebSocketAuthInterceptor implements ChannelInterceptor {

    private static final Pattern PRIVATE_PLAYER_QUEUE =
            Pattern.compile("^/queue/matches/\\d+/players/(\\d+)$");

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;
    private final UserService userService;

    public WebSocketAuthInterceptor(JwtService jwtService,
                                    UserDetailsService userDetailsService,
                                    UserService userService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.userService = userService;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) {
            return message;
        }

        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            authenticateConnect(message, accessor);
        } else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            authorizeSubscribe(message, accessor);
        }

        return message;
    }

    private void authenticateConnect(Message<?> message, StompHeaderAccessor accessor) {
        String authHeader = accessor.getFirstNativeHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            log.warn("WebSocket connection rejected: missing or malformed Authorization header");
            throw new MessageDeliveryException(message, "Missing or malformed Authorization header");
        }
        String token = authHeader.substring(7);
        try {
            String email = jwtService.extractEmail(token);
            if (email != null && jwtService.isTokenValid(token, email)) {
                UserDetails userDetails = userDetailsService.loadUserByUsername(email);
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
                accessor.setUser(authentication);
            } else {
                throw new IllegalArgumentException("Token is not valid");
            }
        } catch (Exception e) {
            log.warn("WebSocket authentication failure: {}", e.getMessage());
            throw new MessageDeliveryException(message, "Invalid or expired authentication token", e);
        }
    }

    private void authorizeSubscribe(Message<?> message, StompHeaderAccessor accessor) {
        String destination = accessor.getDestination();
        if (destination == null) {
            return;
        }
        Matcher matcher = PRIVATE_PLAYER_QUEUE.matcher(destination);
        if (!matcher.matches()) {
            return;
        }

        Principal principal = accessor.getUser();
        if (principal == null || principal.getName() == null) {
            log.warn("Rejected unauthenticated subscription to private queue {}", destination);
            throw new MessageDeliveryException(message, "Authentication required for private match queue");
        }

        Long requestedPlayerId = Long.parseLong(matcher.group(1));
        User authenticatedUser = userService.getEntityByEmail(principal.getName());
        if (authenticatedUser == null || !requestedPlayerId.equals(authenticatedUser.getId())) {
            log.warn("Rejected unauthorized subscription by {} to private queue {}", principal.getName(), destination);
            throw new MessageDeliveryException(message, "Access denied: cannot subscribe to another player's private queue");
        }
    }
}
