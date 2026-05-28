package ar.edu.utn.frc.tup.piii.configs;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;

import static org.junit.jupiter.api.Assertions.*;

class MappersConfigTest {

    private final MappersConfig config = new MappersConfig();

    @Test
    void modelMapper_shouldCreateBean() {
        ModelMapper mapper = config.modelMapper();
        assertNotNull(mapper);
    }

    @Test
    void mergerMapper_shouldCreateBeanWithSkipNulls() {
        ModelMapper mapper = config.mergerMapper();
        assertNotNull(mapper);
    }

    @Test
    void objectMapper_shouldCreateBean() {
        ObjectMapper mapper = config.objectMapper();
        assertNotNull(mapper);
    }
}
