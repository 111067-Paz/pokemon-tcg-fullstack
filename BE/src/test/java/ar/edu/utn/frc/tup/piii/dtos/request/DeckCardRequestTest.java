package ar.edu.utn.frc.tup.piii.dtos.request;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DeckCardRequestTest {

    @Test
    void testRecord() {
        String apiId = "xy1-1";
        String cardName = "Venusaur-EX";
        int quantity = 2;
        
        DeckCardRequest request = new DeckCardRequest(apiId, cardName, quantity);
        
        assertEquals(apiId, request.cardApiId());
        assertEquals(cardName, request.cardName());
        assertEquals(quantity, request.quantity());
    }
}
