package pl.exceptionhandled.repetitio.auth.adapter.in.web;

import io.swagger.v3.oas.annotations.Parameter;
import java.util.UUID;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.exceptionhandled.repetitio.auth.application.service.SessionService;

@RestController
public class SessionController {
    private final SessionService sessions;
    private final SessionCookies cookies;

    public SessionController(SessionService sessions, SessionCookies cookies) {
        this.sessions = sessions;
        this.cookies = cookies;
    }

    @PostMapping("/api/v1/auth/refresh")
    AccountController.TokenResponse refresh(@Parameter(hidden = true) @CookieValue(name = "refresh_token", required = false) String token,
            HttpServletResponse response) {
        var issued = sessions.refresh(token);
        cookies.set(response, issued.refreshToken(), issued.refreshExpiresAt());
        return new AccountController.TokenResponse(issued.accessToken(), "Bearer", issued.expiresAt());
    }

    @PostMapping("/api/v1/auth/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(@AuthenticationPrincipal Jwt jwt, HttpServletResponse response) {
        sessions.logout(new SessionService.Logout(UUID.fromString(jwt.getSubject()),
                UUID.fromString(jwt.getClaimAsString("sid")), jwt.getId(), jwt.getExpiresAt()));
        cookies.clear(response);
    }
}
