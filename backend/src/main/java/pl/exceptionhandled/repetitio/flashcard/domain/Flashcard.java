package pl.exceptionhandled.repetitio.flashcard.domain;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import pl.exceptionhandled.repetitio.shared.domain.Checks;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

public record Flashcard(UUID id, UUID subjectId, UUID deckId, String question, String answer, Set<UUID> sourceNoteIds,
        Instant createdAt, Instant updatedAt, long version) {
    public Flashcard {
        question = Checks.text(question, 4000, "Question");
        answer = Checks.text(answer, 8000, "Answer");
        if (sourceNoteIds == null || sourceNoteIds.size() > 50 || sourceNoteIds.stream().anyMatch(java.util.Objects::isNull)) {
            throw new DomainException(DomainException.Kind.INVALID, "At most 50 source notes are allowed.");
        }
        sourceNoteIds = Set.copyOf(sourceNoteIds);
    }

    public Flashcard update(String question, String answer, Set<UUID> sources, long expectedVersion, Instant now) {
        Checks.version(version, expectedVersion);
        return new Flashcard(id, subjectId, deckId, question, answer, sources, createdAt, now, version);
    }
}
