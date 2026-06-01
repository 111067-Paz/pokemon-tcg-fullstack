package ar.edu.utn.frc.tup.piii.mapper;

import ar.edu.utn.frc.tup.piii.dtos.response.UserDTO;
import ar.edu.utn.frc.tup.piii.entities.User;
import ar.edu.utn.frc.tup.piii.mappers.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class UserMapperTest {

    private UserMapper userMapper;
    private User user;

    @BeforeEach
    void setUp() {
        userMapper = new UserMapper();
        user = new User("testuser", "test@example.com", "encodedPass");
        setField(user, "id", 1L);
        user.setActive(true);
        setField(user, "createdAt", LocalDateTime.now());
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
    void toDTO_shouldMapCorrectly() {
        UserDTO dto = userMapper.toDTO(user);

        assertEquals(1L, dto.id());
        assertEquals("testuser", dto.username());
        assertEquals("test@example.com", dto.email());
        assertTrue(dto.isActive());
        assertNotNull(dto.createdAt());
    }

    @Test
    void toDTO_shouldReturnNullWhenUserIsNull() {
        assertNull(userMapper.toDTO(null));
    }
}
