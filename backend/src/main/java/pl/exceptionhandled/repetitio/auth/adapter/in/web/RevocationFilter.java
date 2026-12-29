package pl.exceptionhandled.repetitio.auth.adapter.in.web;

import java.io.IOException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;
import pl.exceptionhandled.repetitio.auth.application.port.out.SecurityStore;
import pl.exceptionhandled.repetitio.shared.adapter.in.web.SecurityProblems;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

public class RevocationFilter extends OncePerRequestFilter {
    private final SecurityStore security;
    private final SecurityProblems problems;

    public RevocationFilter(SecurityStore security, SecurityProblems problems) {
        this.security = security;
        this.problems = problems;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwt) {
            try {
                if (security.isRevoked(jwt.getToken().getId())) {
                    SecurityContextHolder.clearContext();
                    problems.write(response, 401, "Authentication failed.");
                    return;
                }
            } catch (DomainException exception) {
                problems.write(response, 503, "Service temporarily unavailable.");
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
