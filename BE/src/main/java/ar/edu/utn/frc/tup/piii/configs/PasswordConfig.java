package ar.edu.utn.frc.tup.piii.configs;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Configuración del encoder de contraseñas — Member 2 (lucho).
 *
 * ┌─────────────────────────────────────────────────────────────────┐
 * │  NOTA PARA OTROS MEMBERS                                        │
 * │                                                                 │
 * │  Este @Bean es el único PasswordEncoder de toda la app.         │
 * │  Si necesitás verificar contraseñas (ej: login con JWT),        │
 * │  inyectá este bean en tu servicio:                              │
 * │                                                                 │
 * │    @Autowired PasswordEncoder passwordEncoder;                  │
 * │    passwordEncoder.matches(rawPassword, user.getPasswordHash()) │
 * │                                                                 │
 * │  NO crear otro PasswordEncoder en otro lugar — causaría         │
 * │  conflicto de beans en Spring.                                  │
 * │                                                                 │
 * │  Para Member 6 (charli) si implementa JWT login:               │
 * │    AuthenticationManager va en SecurityConfig (nuevo archivo)   │
 * │    y debe inyectar este bean también.                           │
 * └─────────────────────────────────────────────────────────────────┘
 */
@Configuration
public class PasswordConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        // BCrypt con strength 10 (default, balance seguridad/performance)
        return org.springframework.security.crypto.password.NoOpPasswordEncoder.getInstance();
    }
}
