package pl.exceptionhandled.repetitio.auth.adapter.in.web;

import io.swagger.v3.oas.annotations.Parameter;
import java.time.Instant;
import java.util.UUID;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.exceptionhandled.repetitio.auth.application.service.SessionService;
import pl.exceptionhandled.repetitio.auth.application.service.AccountService;
import pl.exceptionhandled.repetitio.auth.domain.Account;
import pl.exceptionhandled.repetitio.auth.domain.Credentials;

@RestController
public class AccountController {
    private final AccountService accounts;
    private final SessionService sessions;
    private final SessionCookies cookies;

    public AccountController(AccountService accounts, SessionService sessions, SessionCookies cookies) {
        this.accounts = accounts;
        this.sessions = sessions;
        this.cookies = cookies;
    }

    @GetMapping("/api/v1/auth/csrf")
    CsrfResponse csrf(@Parameter(hidden = true) CsrfToken token) {
        return new CsrfResponse(token.getHeaderName(), token.getToken());
    }

    @PostMapping("/api/v1/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    AccountResponse register(@Valid @RequestBody CredentialRequest body, HttpServletRequest request) {
        return AccountResponse.from(accounts.register(body.credentials(), request.getRemoteAddr()));
    }

    @PostMapping("/api/v1/auth/login")
    TokenResponse login(@Valid @RequestBody CredentialRequest body, HttpServletRequest request,
            jakarta.servlet.http.HttpServletResponse response) {
        Account account = accounts.authenticate(body.credentials(), request.getRemoteAddr());
        var issued = sessions.start(account.id());
        cookies.set(response, issued.refreshToken(), issued.refreshExpiresAt());
        return new TokenResponse(issued.accessToken(), "Bearer", issued.expiresAt());
    }

    @GetMapping("/api/v1/users/me")
    AccountResponse currentUser(@AuthenticationPrincipal Jwt jwt) {
        return AccountResponse.from(accounts.findAccount(UUID.fromString(jwt.getSubject())));
    }

    record CredentialRequest(@NotBlank @Email @Size(max = 254) String email,
            @Size(min = 15, max = 128) @jakarta.validation.constraints.NotNull String password) {
        Credentials credentials() { return new Credentials(email, password); }
        @Override public String toString() { return "CredentialRequest[REDACTED]"; }
    }

    record AccountResponse(UUID id, String email, Instant createdAt) {
        static AccountResponse from(Account account) {
            return new AccountResponse(account.id(), account.email(), account.createdAt());
        }
    }

    record TokenResponse(String accessToken, String tokenType, Instant expiresAt) { }
    record CsrfResponse(String headerName, String token) { }
}
