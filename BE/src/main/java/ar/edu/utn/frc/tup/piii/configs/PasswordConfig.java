package ar.edu.utn.frc.tup.piii.configs;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

// ┌─────────────────────────────────────────────────────┐
// │  PENDIENTE: JWT/login no está asignado en el SDD.   │
// │  Quien lo implemente inyecta este bean directamente  │
// │  con @Autowired PasswordEncoder passwordEncoder.     │
// └─────────────────────────────────────────────────────┘
@Configuration
public class PasswordConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        // BCrypt con strength 10 (default, balance seguridad/performance)
        //return new BCryptPasswordEncoder(10);
        return org.springframework.security.crypto.password.NoOpPasswordEncoder.getInstance();
    }
}
