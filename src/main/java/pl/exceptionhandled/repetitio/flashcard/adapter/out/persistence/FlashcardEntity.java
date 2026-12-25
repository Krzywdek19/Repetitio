package pl.exceptionhandled.repetitio.flashcard.adapter.out.persistence;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import pl.exceptionhandled.repetitio.flashcard.domain.Flashcard;

@Entity
@Table(name = "flashcards")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
class FlashcardEntity {
    @Id private UUID id;
    private UUID subjectId;
    private UUID deckId;
    private String question;
    private String answer;
    private Instant createdAt;
    private Instant updatedAt;
    @Version private Long version;

    Flashcard toDomain(Set<UUID> sources) {
        return new Flashcard(id, subjectId, deckId, question, answer, sources, createdAt, updatedAt, version);
    }
    static FlashcardEntity from(Flashcard card, Long version) {
        return new FlashcardEntity(card.id(), card.subjectId(), card.deckId(), card.question(), card.answer(),
                card.createdAt(), card.updatedAt(), version);
    }
}
