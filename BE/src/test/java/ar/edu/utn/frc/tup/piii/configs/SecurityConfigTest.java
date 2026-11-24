package ar.edu.utn.frc.tup.piii.configs;

import ar.edu.utn.frc.tup.piii.security.JwtAuthenticationFilter;
import ar.edu.utn.frc.tup.piii.security.UserDetailsServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(MockitoExtension.class)
class SecurityConfigTest {

    @Mock
    private JwtAuthenticationFilter jwtAuthFilter;
    @Mock
    private UserDetailsServiceImpl userDetailsService;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthenticationConfiguration authConfig;

    @Test
    void authenticationProvider_shouldCreateProvider() {
        SecurityConfig config = new SecurityConfig(jwtAuthFilter, userDetailsService, passwordEncoder);
        AuthenticationProvider provider = config.authenticationProvider();

        assertNotNull(provider);
    }

    @Test
    void corsConfigurationSource_shouldUseExplicitOriginsWithoutWildcard() {
        SecurityConfig config = new SecurityConfig(jwtAuthFilter, userDetailsService, passwordEncoder);
        CorsConfigurationSource source = config.corsConfigurationSource();

        assertTrue(source instanceof UrlBasedCorsConfigurationSource);
        CorsConfiguration cors = ((UrlBasedCorsConfigurationSource) source)
                .getCorsConfigurations()
                .get("/**");

        assertNotNull(cors);
        assertNotNull(cors.getAllowedOrigins());
        assertTrue(cors.getAllowedOrigins().contains("http://localhost:4200"));
        assertFalse(cors.getAllowedOrigins().contains("*"));
    }
}
