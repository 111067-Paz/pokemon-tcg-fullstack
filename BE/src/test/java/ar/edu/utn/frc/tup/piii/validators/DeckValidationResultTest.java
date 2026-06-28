package ar.edu.utn.frc.tup.piii.validators;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeckValidationResultTest {

    @Test
    void testDeckValidationResultRecord() {
        // Null list of errors defaults to empty list
        DeckValidationResult result1 = new DeckValidationResult(true, null);
        assertTrue(result1.valid());
        assertNotNull(result1.errors());
        assertTrue(result1.errors().isEmpty());

        // Non-null list is defensively copied
        List<String> originalErrors = new ArrayList<>();
        originalErrors.add("Error 1");
        originalErrors.add("Error 2");

        DeckValidationResult result2 = new DeckValidationResult(false, originalErrors);
        assertFalse(result2.valid());
        assertEquals(2, result2.errors().size());
        assertEquals("Error 1", result2.errors().get(0));

        // Modifying original list shouldn't affect the record's list due to copyOf
        originalErrors.add("Error 3");
        assertEquals(2, result2.errors().size());
    }
}
