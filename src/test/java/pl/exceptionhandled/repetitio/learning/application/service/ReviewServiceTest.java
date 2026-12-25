package pl.exceptionhandled.repetitio.learning.application.service;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import pl.exceptionhandled.repetitio.flashcard.application.port.in.DeckAccess;
import pl.exceptionhandled.repetitio.learning.application.port.out.ReviewStore;
import pl.exceptionhandled.repetitio.learning.application.port.out.SettingsStore;
import pl.exceptionhandled.repetitio.learning.application.port.out.StudyStore;
import pl.exceptionhandled.repetitio.learning.domain.Rating;
import pl.exceptionhandled.repetitio.learning.domain.Review;
import pl.exceptionhandled.repetitio.learning.domain.Study;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ReviewServiceTest {
    private final DeckAccess decks = mock(DeckAccess.class);
    private final StudyStore sessions = mock(StudyStore.class);
    private final ReviewStore reviews = mock(ReviewStore.class);
    private final SettingsStore settings = mock(SettingsStore.class);
    private final UUID user = UUID.randomUUID();
    private final Study.Run run = new Study.Run(UUID.randomUUID(), UUID.randomUUID());
    private final Review.Command command = new Review.Command(run, UUID.randomUUID(), UUID.randomUUID(),
            UUID.randomUUID(), Rating.GOOD);
    private final ReviewService service = new ReviewService(decks, sessions, settings, reviews,
            Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));

    @Test
    void authorizesBeforeLookingUpSessionOrRetry() {
        doThrow(DomainException.notFound()).when(decks).lockOwned(run.deckId(), user);
        assertThrows(DomainException.class, () -> service.submit(user, command));
        verifyNoInteractions(sessions, reviews, settings);
    }

    @Test
    void neverReplaysAgainstAnUnknownSession() {
        when(sessions.find(run)).thenReturn(Optional.empty());
        assertThrows(DomainException.class, () -> service.submit(user, command));
        verifyNoInteractions(reviews, settings);
    }
}
