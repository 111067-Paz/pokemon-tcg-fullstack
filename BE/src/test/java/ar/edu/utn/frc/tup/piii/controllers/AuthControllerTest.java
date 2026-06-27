package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.request.CreateUserRequest;
import ar.edu.utn.frc.tup.piii.dtos.request.LoginRequest;
import ar.edu.utn.frc.tup.piii.dtos.response.AuthResponse;
import ar.edu.utn.frc.tup.piii.entities.User;
import ar.edu.utn.frc.tup.piii.security.JwtService;
import ar.edu.utn.frc.tup.piii.services.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import ar.edu.utn.frc.tup.piii.exceptions.GlobalExceptionHandler;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private UserService userService;
    @Mock
    private JwtService jwtService;
    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthController authController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;
    private User mockUser;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(authController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        objectMapper = new ObjectMapper();
        mockUser = new User("testuser", "test@example.com", "encodedPass");
        setField(mockUser, "id", 1L);
    }

    private void setField(Object target, String fieldName, Object value) {
        try {
            var field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void register_shouldReturnCreatedAndToken() throws Exception {
        CreateUserRequest request = new CreateUserRequest("testuser", "test@example.com", "password123");
        when(userService.create(any())).thenReturn(null);
        when(userService.getEntityByEmail("test@example.com")).thenReturn(mockUser);
        when(jwtService.generateToken("test@example.com")).thenReturn("jwt-token");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").value("jwt-token"))
                .andExpect(jsonPath("$.userId").value(1))
                .andExpect(jsonPath("$.username").value("testuser"))
                .andExpect(jsonPath("$.email").value("test@example.com"));

        verify(userService).create(request);
        verify(userService).getEntityByEmail("test@example.com");
        verify(jwtService).generateToken("test@example.com");
    }

    @Test
    void login_shouldReturnOkAndToken() throws Exception {
        LoginRequest request = new LoginRequest("test@example.com", "password123");
        when(authenticationManager.authenticate(any()))
                .thenReturn(new UsernamePasswordAuthenticationToken("test@example.com", "password123"));
        when(userService.getEntityByEmail("test@example.com")).thenReturn(mockUser);
        when(jwtService.generateToken("test@example.com")).thenReturn("jwt-token");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token"))
                .andExpect(jsonPath("$.userId").value(1));

        verify(authenticationManager).authenticate(any());
        verify(userService).getEntityByEmail("test@example.com");
        verify(jwtService).generateToken("test@example.com");
    }

    @Test
    void register_withInvalidPayload_shouldReturnBadRequest() throws Exception {
        CreateUserRequest request = new CreateUserRequest("", "not-an-email", "short");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed for request payload"))
                .andExpect(jsonPath("$.errors").isArray())
                .andExpect(jsonPath("$.errors[?(@.field == 'username')].code").value(hasItems("NOT_BLANK", "INVALID_SIZE")))
                .andExpect(jsonPath("$.errors[?(@.field == 'email')].code").value(hasItem("INVALID_EMAIL")))
                .andExpect(jsonPath("$.errors[?(@.field == 'password')].code").value(hasItem("INVALID_SIZE")));

        verify(userService, never()).create(any());
    }

    @Test
    void login_withInvalidPayload_shouldReturnBadRequest() throws Exception {
        LoginRequest request = new LoginRequest("not-an-email", "");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed for request payload"))
                .andExpect(jsonPath("$.errors").isArray())
                .andExpect(jsonPath("$.errors[?(@.field == 'email')].code").value(hasItem("INVALID_EMAIL")))
                .andExpect(jsonPath("$.errors[?(@.field == 'password')].code").value(hasItem("NOT_BLANK")));

        verify(authenticationManager, never()).authenticate(any());
    }
}
