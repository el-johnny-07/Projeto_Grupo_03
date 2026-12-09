package br.ufscar.streaming.security;

import br.ufscar.streaming.domain.User;
import br.ufscar.streaming.service.spec.IUserService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Mantém a sessão coerente com o banco: se um administrador alterar o papel ou bloquear a conta,
 * o efeito vale já na próxima requisição (e não apenas no próximo login).
 * <p>Instanciado em {@code WebSecurityConfig} (não é um bean) para entrar somente na cadeia do Spring Security.</p>
 */
public class SessionRefreshFilter extends OncePerRequestFilter {

    private final IUserService userService;

    public SessionRefreshFilter(IUserService userService) {
        this.userService = userService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserDetailsImpl principal) {
            User fresh = userService.buscarPorEmail(principal.getUsername()).orElse(null);
            if (fresh == null || fresh.isBlocked()) {
                SecurityContextHolder.clearContext();
                var session = request.getSession(false);
                if (session != null) {
                    session.invalidate();
                }
            } else if (!fresh.getRole().name().equals(principal.getRole())) {
                UserDetailsImpl updated = new UserDetailsImpl(fresh);
                var token = UsernamePasswordAuthenticationToken.authenticated(updated, null, updated.getAuthorities());
                SecurityContextHolder.getContext().setAuthentication(token);
            }
        }
        chain.doFilter(request, response);
    }
}
