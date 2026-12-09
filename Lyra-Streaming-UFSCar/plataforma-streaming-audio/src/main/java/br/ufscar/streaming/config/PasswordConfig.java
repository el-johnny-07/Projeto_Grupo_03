package br.ufscar.streaming.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Codificador de senhas (BCrypt com salt, RNF006).
 * Fica em classe própria para evitar dependência circular com {@link WebSecurityConfig}
 * (que depende de {@code IUserService}, que depende do {@link PasswordEncoder}).
 */
@Configuration
public class PasswordConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
