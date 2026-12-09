package br.ufscar.streaming.config;

import br.ufscar.streaming.security.SessionRefreshFilter;
import br.ufscar.streaming.service.spec.IUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

/**
 * Controle de acesso por papéis (RBAC): OUVINTE, CRIADOR, MODERADOR e ADMINISTRADOR.
 * <ul>
 *   <li>{@code /admin/**} — ADMINISTRADOR</li>
 *   <li>{@code /moderacao/**} — MODERADOR e ADMINISTRADOR</li>
 *   <li>{@code /estudio/**}, {@code /telemetria/**} e criação de artistas/álbuns — CRIADOR e ADMINISTRADOR</li>
 *   <li>demais páginas — qualquer usuário autenticado</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
public class WebSecurityConfig {

    @Autowired
    private IUserService userService;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .authorizeHttpRequests(authz -> authz
                .requestMatchers("/error", "/login", "/cadastro", "/favicon.ico").permitAll()
                .requestMatchers("/css/**", "/js/**", "/webjars/**").permitAll()
                .requestMatchers("/admin/**").hasRole("ADMINISTRADOR")
                .requestMatchers("/moderacao/**").hasAnyRole("MODERADOR", "ADMINISTRADOR")
                .requestMatchers("/estudio/**", "/telemetria/**", "/artistas/novo", "/artistas/*/albuns")
                    .hasAnyRole("CRIADOR", "ADMINISTRADOR")
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .usernameParameter("email")
                .defaultSuccessUrl("/explorar", true)
                .failureHandler((request, response, exception) -> response.sendRedirect(
                        request.getContextPath() + (exception instanceof LockedException ? "/login?blocked" : "/login?error")))
                .permitAll())
            .logout(logout -> logout
                .logoutSuccessUrl("/login?logout")
                .deleteCookies("JSESSIONID")
                .permitAll())
            .addFilterBefore(new SessionRefreshFilter(userService), AuthorizationFilter.class);
        return http.build();
    }
}
