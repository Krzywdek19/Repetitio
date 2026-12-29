package pl.exceptionhandled.repetitio.auth.adapter.out.persistence;

import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pl.exceptionhandled.repetitio.auth.application.port.out.AccountStore;
import pl.exceptionhandled.repetitio.auth.domain.Account;

@Component
public class JpaAccountStore implements AccountStore {
    private final AccountRepository repository;

    public JpaAccountStore(AccountRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public Account create(Account account) {
        return repository.saveAndFlush(new AccountEntity(account.id(), account.email(),
                account.passwordHash(), account.createdAt(), account.updatedAt())).toDomain();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Account> findByEmail(String email) {
        return repository.findByEmail(email).map(AccountEntity::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Account> findById(UUID userId) {
        return repository.findById(userId).map(AccountEntity::toDomain);
    }
}
