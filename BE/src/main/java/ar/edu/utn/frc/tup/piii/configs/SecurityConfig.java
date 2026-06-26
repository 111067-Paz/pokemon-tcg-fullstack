package ar.edu.utn.frc.tup.piii.configs;

import ar.edu.utn.frc.tup.piii.security.JwtAuthenticationFilter;
import ar.edu.utn.frc.tup.piii.security.UserDetailsServiceImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;


/**
 * Configuración de seguridad — Member 2 (lucho).
 *
 * ┌─────────────────────────────────────────────────────────────────┐
 * │  ENDPOINTS PÚBLICOS (sin JWT):                                  │
 * │    POST /api/auth/register                                      │
 * │    POST /api/auth/login                                         │
 * │    GET  /api/cards/**  (catálogo — Member 1)                   │
 * │    GET  /swagger-ui/**, /v3/api-docs/**                         │
 * │                                                                 │
 * │  TODOS LOS DEMÁS endpoints requieren JWT en el header:          │
 * │    Authorization: Bearer {token}                               │
 * │                                                                 │
 * │  INTEGRACIÓN MEMBER 6 (charli — WebSocket):                    │
 * │  Los endpoints WebSocket (/ws/**) necesitan configuración       │
 * │  adicional de CORS y autenticación STOMP. Podés agregar         │
 * │  .requestMatchers("/ws/**").permitAll() aquí temporalmente      │
 * │  mientras desarrollás, y luego implementar                      │
 * │  WebSocketAuthInterceptor usando JwtService del paquete         │
 * │  ar.edu.utn.frc.tup.piii.security.                             │
 * │                                                                 │
 * │  INTEGRACIÓN MEMBER 4 (lucas — Match):                         │
 * │  Tus endpoints /api/matches/** quedan protegidos                │
 * │  automáticamente. No necesitás cambiar nada acá.               │
 * └─────────────────────────────────────────────────────────────────┘
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthFilter;
    private final UserDetailsServiceImpl userDetailsService;
    private final PasswordEncoder         passwordEncoder;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthFilter,
                          UserDetailsServiceImpl userDetailsService,
                          PasswordEncoder passwordEncoder) {
        this.jwtAuthFilter     = jwtAuthFilter;
        this.userDetailsService = userDetailsService;
        this.passwordEncoder    = passwordEncoder;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Autenticación — públicos
                        .requestMatchers("/api/auth/**").permitAll()
                        // Catálogo de cartas — público de lectura (GET) (Member 1)
                        .requestMatchers(HttpMethod.GET, "/api/cards/**").permitAll()
                        // Registro público de jugadores (POST /api/players)
                        .requestMatchers(HttpMethod.POST, "/api/players").permitAll()
                        // Swagger / OpenAPI — público
                        .requestMatchers(
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs",
                                "/v3/api-docs/**"
                        ).permitAll()
                        // H2 console — solo desarrollo
                        .requestMatchers("/h2-console/**").permitAll()
                        // WebSocket handshake público (autenticación delegada a interceptores)
                        .requestMatchers("/ws/**").permitAll()
                        // Health checks
                        .requestMatchers("/api/health").permitAll()
                        .requestMatchers("/actuator/**").permitAll()
                        // Todo lo demás requiere autenticación por JWT
                        .anyRequest().authenticated()
                )
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
                // Necesario para H2 console en desarrollo
                .headers(headers -> headers.frameOptions(frame -> frame.disable()));

        return http.build();
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        // Use the constructor that accepts UserDetailsService to match the
        // Spring Security version in the project's dependencies.
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
