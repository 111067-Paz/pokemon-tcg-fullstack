package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.request.CreateUserRequest;
import ar.edu.utn.frc.tup.piii.dtos.request.UpdateUserRequest;
import ar.edu.utn.frc.tup.piii.dtos.response.UserDTO;
import ar.edu.utn.frc.tup.piii.exceptions.GlobalExceptionHandler;
import ar.edu.utn.frc.tup.piii.services.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService userService;

    @InjectMocks
    private UserController userController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;
    private UserDTO ownUserDTO;
    private UserDTO otherUserDTO;

    @BeforeEach
    void setUp() {
        ownUserDTO = new UserDTO(1L, "testuser", "test@example.com", true, LocalDateTime.now());
        otherUserDTO = new UserDTO(2L, "rival", "rival@example.com", true, LocalDateTime.now());

        UserDetails mockUserDetails = mock(UserDetails.class);
        lenient().when(mockUserDetails.getUsername()).thenReturn("test@example.com");
        lenient().when(userService.findByEmail("test@example.com")).thenReturn(ownUserDTO);

        mockMvc = MockMvcBuilders.standaloneSetup(userController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new HandlerMethodArgumentResolver() {
                    @Override
                    public boolean supportsParameter(MethodParameter parameter) {
                        return parameter.getParameterType().isAssignableFrom(UserDetails.class);
                    }

                    @Override
                    public Object resolveArgument(MethodParameter parameter, ModelAndViewContainer mavContainer,
                                                  NativeWebRequest webRequest, WebDataBinderFactory binderFactory) {
                        return mockUserDetails;
                    }
                })
                .build();
        objectMapper = new ObjectMapper();
    }

    @Test
    void getAll_shouldReturnListAndRedactThirdPartyEmails() throws Exception {
        when(userService.findAll()).thenReturn(List.of(ownUserDTO, otherUserDTO));

        mockMvc.perform(get("/api/players"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].email").value("test@example.com"))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].username").value("rival"))
                .andExpect(jsonPath("$[1].email").value(nullValue()));

        verify(userService).findAll();
    }

    @Test
    void getById_ownProfile_shouldReturnEmail() throws Exception {
        when(userService.findById(1L)).thenReturn(ownUserDTO);

        mockMvc.perform(get("/api/players/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("test@example.com"));

        verify(userService).findById(1L);
    }

    @Test
    void getById_otherPlayer_shouldRedactEmail() throws Exception {
        when(userService.findById(2L)).thenReturn(otherUserDTO);

        mockMvc.perform(get("/api/players/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.username").value("rival"))
                .andExpect(jsonPath("$.email").value(nullValue()));

        verify(userService).findById(2L);
    }

    @Test
    void getByUsername_ownProfile_shouldReturnEmail() throws Exception {
        when(userService.findByUsername("testuser")).thenReturn(ownUserDTO);

        mockMvc.perform(get("/api/players/username/testuser"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("testuser"))
                .andExpect(jsonPath("$.email").value("test@example.com"));

        verify(userService).findByUsername("testuser");
    }

    @Test
    void getByUsername_otherPlayer_shouldRedactEmail() throws Exception {
        when(userService.findByUsername("rival")).thenReturn(otherUserDTO);

        mockMvc.perform(get("/api/players/username/rival"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("rival"))
                .andExpect(jsonPath("$.email").value(nullValue()));

        verify(userService).findByUsername("rival");
    }

    @Test
    void create_shouldReturnCreated() throws Exception {
        CreateUserRequest request = new CreateUserRequest("testuser", "test@example.com", "password");
        when(userService.create(any())).thenReturn(ownUserDTO);

        mockMvc.perform(post("/api/players")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));

        verify(userService).create(any());
    }

    @Test
    void update_ownProfile_shouldReturnOk() throws Exception {
        UpdateUserRequest request = new UpdateUserRequest("newname", null, null);
        when(userService.update(eq(1L), any())).thenReturn(ownUserDTO);

        mockMvc.perform(put("/api/players/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        verify(userService).update(eq(1L), any());
    }

    @Test
    void update_otherPlayer_shouldReturnForbidden() throws Exception {
        UpdateUserRequest request = new UpdateUserRequest("hijacked", null, null);

        mockMvc.perform(put("/api/players/2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());

        verify(userService, never()).update(any(), any());
    }

    @Test
    void deactivate_ownProfile_shouldReturnNoContent() throws Exception {
        doNothing().when(userService).deactivate(1L);

        mockMvc.perform(delete("/api/players/1"))
                .andExpect(status().isNoContent());

        verify(userService).deactivate(1L);
    }

    @Test
    void deactivate_otherPlayer_shouldReturnForbidden() throws Exception {
        mockMvc.perform(delete("/api/players/2"))
                .andExpect(status().isForbidden());

        verify(userService, never()).deactivate(any());
    }

    @Test
    void getAll_whenUserDetailsIsNull_shouldThrowIllegalArgumentException() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> userController.getAll(null)
        );
        assertEquals("Authenticated user is required to access player profiles.", exception.getMessage());
    }
}
