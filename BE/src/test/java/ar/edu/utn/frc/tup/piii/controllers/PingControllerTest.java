package ar.edu.utn.frc.tup.piii.controllers;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Unit test for PingController using @WebMvcTest (no database required).
 */
@WebMvcTest(PingController.class)
class PingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("GET /ping: returns 200 with 'pong' response")
    void ping_returns200_withPong() throws Exception {
        // WHEN & THEN
        mockMvc.perform(get("/ping"))
            .andExpect(status().isOk())
            .andExpect(content().string(containsString("pong")));
    }
}
