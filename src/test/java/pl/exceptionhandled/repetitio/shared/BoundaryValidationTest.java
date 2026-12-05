package pl.exceptionhandled.repetitio.shared;

import org.junit.jupiter.api.Test;
import pl.exceptionhandled.repetitio.shared.application.PageQuery;
import pl.exceptionhandled.repetitio.shared.domain.Checks;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BoundaryValidationTest {
    @Test
    void shouldRejectUnboundedOrNegativePagination() {
        assertThatThrownBy(() -> new PageQuery(-1, 20)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> new PageQuery(0, 101)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> new PageQuery(10001, 20)).isInstanceOf(DomainException.class);
        assertThat(new PageQuery(0, 100).size()).isEqualTo(100);
    }

    @Test
    void shouldRejectStaleWritesAndInvalidNames() {
        assertThatThrownBy(() -> Checks.version(2, 1)).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> Checks.text("  ", 120, "Name")).isInstanceOf(DomainException.class);
        assertThat(Checks.text(" Biology ", 120, "Name")).isEqualTo("Biology");
    }
}
