package ar.edu.utn.frc.tup.piii.controllers;

import ar.edu.utn.frc.tup.piii.dtos.request.CreateUserRequest;
import ar.edu.utn.frc.tup.piii.dtos.request.UpdateUserRequest;
import ar.edu.utn.frc.tup.piii.dtos.response.UserDTO;
import ar.edu.utn.frc.tup.piii.services.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService userService;

    @InjectMocks
    private UserController userController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;
    private UserDTO mockUserDTO;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(userController).build();
        objectMapper = new ObjectMapper();
        mockUserDTO = new UserDTO(1L, "testuser", "test@example.com", true, LocalDateTime.now());
    }

    @Test
    void getAll_shouldReturnList() throws Exception {
        when(userService.findAll()).thenReturn(List.of(mockUserDTO));

        mockMvc.perform(get("/api/players"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].username").value("testuser"));

        verify(userService).findAll();
    }

    @Test
    void getById_shouldReturnUser() throws Exception {
        when(userService.findById(1L)).thenReturn(mockUserDTO);

        mockMvc.perform(get("/api/players/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        verify(userService).findById(1L);
    }

    @Test
    void getByUsername_shouldReturnUser() throws Exception {
        when(userService.findByUsername("testuser")).thenReturn(mockUserDTO);

        mockMvc.perform(get("/api/players/username/testuser"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("testuser"));

        verify(userService).findByUsername("testuser");
    }

    @Test
    void create_shouldReturnCreated() throws Exception {
        CreateUserRequest request = new CreateUserRequest("testuser", "test@example.com", "password");
        when(userService.create(any())).thenReturn(mockUserDTO);

        mockMvc.perform(post("/api/players")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));

        verify(userService).create(any());
    }

    @Test
    void update_shouldReturnOk() throws Exception {
        UpdateUserRequest request = new UpdateUserRequest("newname", null, null);
        when(userService.update(eq(1L), any())).thenReturn(mockUserDTO);

        mockMvc.perform(put("/api/players/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        verify(userService).update(eq(1L), any());
    }

    @Test
    void deactivate_shouldReturnNoContent() throws Exception {
        doNothing().when(userService).deactivate(1L);

        mockMvc.perform(delete("/api/players/1"))
                .andExpect(status().isNoContent());

        verify(userService).deactivate(1L);
    }
}
