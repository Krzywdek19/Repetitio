package pl.exceptionhandled.repetitio.auth.application.service;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import pl.exceptionhandled.repetitio.auth.application.port.out.AccountStore;
import pl.exceptionhandled.repetitio.auth.application.port.out.PasswordHasher;
import pl.exceptionhandled.repetitio.auth.application.port.out.SecurityStore;
import pl.exceptionhandled.repetitio.auth.domain.Account;
import pl.exceptionhandled.repetitio.auth.domain.Credentials;
import pl.exceptionhandled.repetitio.configuration.RateLimitProperties;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

@Service
public class AccountService {
    private final AccountStore accounts;
    private final PasswordHasher passwords;
    private final SecurityStore security;
    private final RateLimitProperties limits;
    private final Clock clock;

    public AccountService(AccountStore accounts, PasswordHasher passwords, SecurityStore security,
            RateLimitProperties limits, Clock clock) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.security = security;
        this.limits = limits;
        this.clock = clock;
    }

    public Account register(Credentials credentials, String clientIp) {
        var limit = limits.registrationIp();
        security.consume("register-ip", clientIp, limit.maximum(), limit.window());
        String hash = passwords.hash(credentials.password());
        Instant now = clock.instant();
        return accounts.create(new Account(UUID.randomUUID(), credentials.email(), hash, now, now));
    }

    public Account authenticate(Credentials credentials, String clientIp) {
        var ipLimit = limits.loginIp();
        security.consume("login-ip", clientIp, ipLimit.maximum(), ipLimit.window());
        var accountLimit = limits.loginAccount();
        security.consume("login-account", credentials.email(), accountLimit.maximum(), accountLimit.window());
        var account = accounts.findByEmail(credentials.email());
        String hash = account.map(Account::passwordHash).orElseGet(passwords::dummyHash);
        boolean matches = passwords.matches(credentials.password(), hash);
        if (account.isEmpty() || !matches) {
            throw DomainException.unauthorized();
        }
        return account.orElseThrow();
    }

    public Account findAccount(UUID userId) {
        return accounts.findById(userId).orElseThrow(DomainException::unauthorized);
    }
}
