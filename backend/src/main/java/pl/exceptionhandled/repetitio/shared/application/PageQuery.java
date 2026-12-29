package pl.exceptionhandled.repetitio.shared.application;

import pl.exceptionhandled.repetitio.shared.domain.DomainException;

public record PageQuery(int page, int size) {
    public PageQuery {
        if (page < 0 || page > 10000 || size < 1 || size > 100) {
            throw new DomainException(DomainException.Kind.INVALID, "Page must be 0–10000 and size 1–100.");
        }
    }
}
