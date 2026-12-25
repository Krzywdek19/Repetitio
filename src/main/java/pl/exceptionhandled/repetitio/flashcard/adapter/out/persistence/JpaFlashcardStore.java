package pl.exceptionhandled.repetitio.flashcard.adapter.out.persistence;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import pl.exceptionhandled.repetitio.flashcard.application.port.out.FlashcardStore;
import pl.exceptionhandled.repetitio.flashcard.domain.Flashcard;
import pl.exceptionhandled.repetitio.shared.application.PageQuery;
import pl.exceptionhandled.repetitio.shared.application.PageResult;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

@Component
public class JpaFlashcardStore implements FlashcardStore {
    private final FlashcardRepository repository;
    private final NamedParameterJdbcTemplate jdbc;

    public JpaFlashcardStore(FlashcardRepository repository, NamedParameterJdbcTemplate jdbc) {
        this.repository = repository;
        this.jdbc = jdbc;
    }

    @Override public Flashcard create(Flashcard card) {
        var entity = repository.saveAndFlush(FlashcardEntity.from(card, null));
        replaceSources(card);
        return entity.toDomain(card.sourceNoteIds());
    }

    @Override public Flashcard update(Flashcard card) {
        // Explicit CAS increments the version even when only source relationships change.
        int updated = repository.updateVersioned(card.id(), card.question(), card.answer(), card.updatedAt(), card.version());
        if (updated != 1) { throw DomainException.conflict(); }
        replaceSources(card);
        return new Flashcard(card.id(), card.subjectId(), card.deckId(), card.question(), card.answer(), card.sourceNoteIds(),
                card.createdAt(), card.updatedAt(), card.version() + 1);
    }

    @Override public Optional<Flashcard> findOwned(UUID flashcardId, UUID userId) {
        return repository.findOwned(flashcardId, userId)
                .map(entity -> entity.toDomain(sources(List.of(flashcardId)).getOrDefault(flashcardId, Set.of())));
    }

    @Override public PageResult<Flashcard> listOwned(UUID userId, UUID subjectId, UUID deckId, PageQuery query) {
        var page = repository.listOwned(userId, subjectId, deckId, PageRequest.of(query.page(), query.size()));
        var sources = sources(page.getContent().stream().map(FlashcardEntity::getId).toList());
        var cards = page.getContent().stream().map(entity -> entity.toDomain(sources.getOrDefault(entity.getId(), Set.of()))).toList();
        return new PageResult<>(cards, query.page(), query.size(), page.getTotalElements());
    }

    @Override public void delete(Flashcard card) {
        repository.delete(FlashcardEntity.from(card, card.version()));
        repository.flush();
    }

    private Map<UUID, Set<UUID>> sources(List<UUID> cardIds) {
        Map<UUID, Set<UUID>> result = new HashMap<>();
        if (cardIds.isEmpty()) { return result; }
        jdbc.query("SELECT flashcard_id, note_id FROM flashcard_sources WHERE flashcard_id IN (:ids)",
                Map.of("ids", cardIds), (org.springframework.jdbc.core.RowCallbackHandler) row -> {
                    UUID cardId = row.getObject("flashcard_id", UUID.class);
                    result.computeIfAbsent(cardId, ignored -> new HashSet<>()).add(row.getObject("note_id", UUID.class));
                });
        return result;
    }

    private void replaceSources(Flashcard card) {
        jdbc.update("DELETE FROM flashcard_sources WHERE flashcard_id=:id", Map.of("id", card.id()));
        for (UUID noteId : card.sourceNoteIds().stream().sorted().toList()) {
            jdbc.update("INSERT INTO flashcard_sources(flashcard_id, note_id, subject_id) VALUES (:card, :note, :subject)",
                    Map.of("card", card.id(), "note", noteId, "subject", card.subjectId()));
        }
    }
}
