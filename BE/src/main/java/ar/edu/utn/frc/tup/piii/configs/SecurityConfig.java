package ar.edu.utn.frc.tup.piii.configs;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;



//Esta clase es para probar los post
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable()) // Desactiva CSRF para poder hacer POST sin tokens
                .authorizeHttpRequests(auth -> auth
                        .anyRequest().authenticated() // Mantiene el requisito de estar logueado
                )
                .httpBasic(Customizer.withDefaults()) // Permite autenticación básica (usuario/pass)
                .formLogin(Customizer.withDefaults());

        return http.build();
    }
}
