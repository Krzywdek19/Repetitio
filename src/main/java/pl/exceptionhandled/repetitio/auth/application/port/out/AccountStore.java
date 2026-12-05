package pl.exceptionhandled.repetitio.auth.application.port.out;

import java.util.Optional;
import java.util.UUID;
import pl.exceptionhandled.repetitio.auth.domain.Account;

public interface AccountStore {
    Account create(Account account);
    Optional<Account> findByEmail(String email);
    Optional<Account> findById(UUID userId);
}
