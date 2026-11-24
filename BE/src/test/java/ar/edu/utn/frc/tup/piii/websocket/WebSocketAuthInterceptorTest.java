package ar.edu.utn.frc.tup.piii.websocket;

import ar.edu.utn.frc.tup.piii.entities.User;
import ar.edu.utn.frc.tup.piii.security.JwtService;
import ar.edu.utn.frc.tup.piii.services.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class WebSocketAuthInterceptorTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private UserDetailsService userDetailsService;

    @Mock
    private UserService userService;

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

        Message<?> result = webSocketAuthInterceptor.preSend(message, messageChannel);

        assertNotNull(result);
        StompHeaderAccessor resultAccessor = StompHeaderAccessor.getAccessor(result, StompHeaderAccessor.class);
        assertNotNull(resultAccessor.getUser());
        verify(jwtService).extractEmail(token);
        verify(userDetailsService).loadUserByUsername(email);
    }

    @Test
    public void testPreSend_ConnectWithInvalidToken() {
        String token = "invalid.jwt.token";
        String email = "test@example.com";
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.setNativeHeader("Authorization", "Bearer " + token);
        accessor.setLeaveMutable(true);
        Message<?> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        when(jwtService.extractEmail(token)).thenReturn(email);
        when(jwtService.isTokenValid(token, email)).thenReturn(false);

        assertThrows(MessageDeliveryException.class, () ->
                webSocketAuthInterceptor.preSend(message, messageChannel)
        );
        verify(userDetailsService, never()).loadUserByUsername(anyString());
    }

    @Test
    public void testPreSend_NotConnectCommand() {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SEND);
        accessor.setNativeHeader("Authorization", "Bearer valid.token");
        accessor.setLeaveMutable(true);
        Message<?> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        Message<?> result = webSocketAuthInterceptor.preSend(message, messageChannel);

        StompHeaderAccessor resultAccessor = StompHeaderAccessor.getAccessor(result, StompHeaderAccessor.class);
        assertNull(resultAccessor.getUser());
        verify(jwtService, never()).extractEmail(anyString());
    }

    @Test
    public void testPreSend_ExceptionCaught() {
        String token = "error.jwt.token";
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.setNativeHeader("Authorization", "Bearer " + token);
        accessor.setLeaveMutable(true);
        Message<?> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        when(jwtService.extractEmail(token)).thenThrow(new RuntimeException("JWT error"));

        assertThrows(MessageDeliveryException.class, () ->
                webSocketAuthInterceptor.preSend(message, messageChannel)
        );
    }

    @Test
    public void testPreSend_ConnectWithMissingToken() {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.setLeaveMutable(true);
        Message<?> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        assertThrows(MessageDeliveryException.class, () ->
                webSocketAuthInterceptor.preSend(message, messageChannel)
        );
    }

    @Test
    public void testPreSend_ConnectWithMalformedToken() {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.CONNECT);
        accessor.setNativeHeader("Authorization", "invalid_format_token");
        accessor.setLeaveMutable(true);
        Message<?> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        assertThrows(MessageDeliveryException.class, () ->
                webSocketAuthInterceptor.preSend(message, messageChannel)
        );
    }

    @Test
    public void testPreSend_SubscribeOwnPrivateQueue_Allowed() {
        String email = "player1@example.com";
        User user = new User("player1", email, "hash");
        user.setId(5L);
        when(userService.getEntityByEmail(email)).thenReturn(user);

        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        accessor.setDestination("/queue/matches/10/players/5");
        accessor.setUser(new UsernamePasswordAuthenticationToken(email, null, Collections.emptyList()));
        accessor.setLeaveMutable(true);
        Message<?> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        Message<?> result = webSocketAuthInterceptor.preSend(message, messageChannel);

        assertNotNull(result);
        verify(userService).getEntityByEmail(email);
    }

    @Test
    public void testPreSend_SubscribeOtherPlayerPrivateQueue_Rejected() {
        String email = "player1@example.com";
        User user = new User("player1", email, "hash");
        user.setId(5L);
        when(userService.getEntityByEmail(email)).thenReturn(user);

        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        accessor.setDestination("/queue/matches/10/players/99");
        accessor.setUser(new UsernamePasswordAuthenticationToken(email, null, Collections.emptyList()));
        accessor.setLeaveMutable(true);
        Message<?> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        assertThrows(MessageDeliveryException.class, () ->
                webSocketAuthInterceptor.preSend(message, messageChannel)
        );
    }

    @Test
    public void testPreSend_SubscribePrivateQueueUnauthenticated_Rejected() {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        accessor.setDestination("/queue/matches/10/players/5");
        accessor.setLeaveMutable(true);
        Message<?> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        assertThrows(MessageDeliveryException.class, () ->
                webSocketAuthInterceptor.preSend(message, messageChannel)
        );
        verify(userService, never()).getEntityByEmail(anyString());
    }

    @Test
    public void testPreSend_SubscribePublicTopic_Allowed() {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        accessor.setDestination("/topic/matches/10");
        accessor.setLeaveMutable(true);
        Message<?> message = MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());

        Message<?> result = webSocketAuthInterceptor.preSend(message, messageChannel);

        assertNotNull(result);
        verify(userService, never()).getEntityByEmail(anyString());
    }
}
