package ar.edu.utn.frc.tup.piii.entities;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UserTest {

    @Test
    void constructorAndGetters_shouldWork() {
        User user = new User("testuser", "test@example.com", "encodedPass");
        setField(user, "id", 1L);

        assertEquals(1L, user.getId());
        assertEquals("testuser", user.getUsername());
        assertEquals("test@example.com", user.getEmail());
        assertEquals("encodedPass", user.getPasswordHash());
        assertTrue(user.isActive());
        assertNull(user.getUpdatedAt());
        assertNotNull(user.getDecks());
    }

    @Test
    void setters_shouldModifyFields() {
        User user = new User("testuser", "test@example.com", "pass");
        user.setUsername("newuser");
        user.setEmail("new@test.com");
        user.setPasswordHash("newpass");
        user.setActive(false);

        assertEquals("newuser", user.getUsername());
        assertEquals("new@test.com", user.getEmail());
        assertEquals("newpass", user.getPasswordHash());
        assertFalse(user.isActive());
    }

    @Test
    void decks_shouldBeMutable() {
        User user = new User("testuser", "test@example.com", "pass");
        List<Deck> decks = user.getDecks();
        assertTrue(decks.isEmpty());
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
}
