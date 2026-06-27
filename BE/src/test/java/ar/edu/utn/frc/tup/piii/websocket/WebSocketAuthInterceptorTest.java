package ar.edu.utn.frc.tup.piii.websocket;

import ar.edu.utn.frc.tup.piii.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

public class WebSocketAuthInterceptorTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private UserDetailsService userDetailsService;

    @InjectMocks
    private WebSocketAuthInterceptor webSocketAuthInterceptor;

    @Mock
    private MessageChannel messageChannel;

    @BeforeEach
    public void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    public void testPreSend_ConnectWithValidToken() {
        // Arrange
        String token = "valid.jwt.token";
        String email = "test@example.com";
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.setNativeHeader("Authorization", "Bearer " + token);
        accessor.setLeaveMutable(true);
        Message<?> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        UserDetails userDetails = mock(UserDetails.class);
        when(userDetails.getAuthorities()).thenReturn(Collections.emptyList());

        when(jwtService.extractEmail(token)).thenReturn(email);
        when(jwtService.isTokenValid(token, email)).thenReturn(true);
        when(userDetailsService.loadUserByUsername(email)).thenReturn(userDetails);

        // Act
        Message<?> result = webSocketAuthInterceptor.preSend(message, messageChannel);

        // Assert
        assertNotNull(result);
        StompHeaderAccessor resultAccessor = StompHeaderAccessor.getAccessor(result, StompHeaderAccessor.class);
        assertNotNull(resultAccessor.getUser());
        verify(jwtService).extractEmail(token);
        verify(userDetailsService).loadUserByUsername(email);
    }

    @Test
    public void testPreSend_ConnectWithInvalidToken() {
        // Arrange
        String token = "invalid.jwt.token";
        String email = "test@example.com";
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.setNativeHeader("Authorization", "Bearer " + token);
        accessor.setLeaveMutable(true);
        Message<?> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        when(jwtService.extractEmail(token)).thenReturn(email);
        when(jwtService.isTokenValid(token, email)).thenReturn(false);

        // Act & Assert
        assertThrows(org.springframework.messaging.MessageDeliveryException.class, () -> {
            webSocketAuthInterceptor.preSend(message, messageChannel);
        });
        verify(userDetailsService, never()).loadUserByUsername(anyString());
    }

    @Test
    public void testPreSend_NotConnectCommand() {
        // Arrange
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SEND);
        accessor.setNativeHeader("Authorization", "Bearer valid.token");
        accessor.setLeaveMutable(true);
        Message<?> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        // Act
        Message<?> result = webSocketAuthInterceptor.preSend(message, messageChannel);

        // Assert
        StompHeaderAccessor resultAccessor = StompHeaderAccessor.getAccessor(result, StompHeaderAccessor.class);
        assertNull(resultAccessor.getUser());
        verify(jwtService, never()).extractEmail(anyString());
    }

    @Test
    public void testPreSend_ExceptionCaught() {
        // Arrange
        String token = "error.jwt.token";
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.setNativeHeader("Authorization", "Bearer " + token);
        accessor.setLeaveMutable(true);
        Message<?> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        when(jwtService.extractEmail(token)).thenThrow(new RuntimeException("JWT error"));

        // Act & Assert
        assertThrows(org.springframework.messaging.MessageDeliveryException.class, () -> {
            webSocketAuthInterceptor.preSend(message, messageChannel);
        });
    }

    @Test
    public void testPreSend_ConnectWithMissingToken() {
        // Arrange
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.setLeaveMutable(true);
        Message<?> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        // Act & Assert
        assertThrows(org.springframework.messaging.MessageDeliveryException.class, () -> {
            webSocketAuthInterceptor.preSend(message, messageChannel);
        });
    }

    @Test
    public void testPreSend_ConnectWithMalformedToken() {
        // Arrange
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.setNativeHeader("Authorization", "invalid_format_token");
        accessor.setLeaveMutable(true);
        Message<?> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        // Act & Assert
        assertThrows(org.springframework.messaging.MessageDeliveryException.class, () -> {
            webSocketAuthInterceptor.preSend(message, messageChannel);
        });
    }
}
