package pl.exceptionhandled.repetitio.flashcard.adapter.out.persistence;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface FlashcardRepository extends JpaRepository<FlashcardEntity, UUID> {
    @Query(value = "SELECT f.* FROM flashcards f JOIN subjects s ON s.id=f.subject_id WHERE f.id=:flashcardId AND s.user_id=:userId",
            nativeQuery = true)
    Optional<FlashcardEntity> findOwned(UUID flashcardId, UUID userId);

    @Query(value = """
            SELECT f.* FROM flashcards f JOIN subjects s ON s.id=f.subject_id
            WHERE s.user_id=:userId AND f.subject_id=:subjectId AND (cast(:deckId AS uuid) IS NULL OR f.deck_id=:deckId) ORDER BY f.id
            """, countQuery = """
            SELECT count(*) FROM flashcards f JOIN subjects s ON s.id=f.subject_id
            WHERE s.user_id=:userId AND f.subject_id=:subjectId AND (cast(:deckId AS uuid) IS NULL OR f.deck_id=:deckId)
            """, nativeQuery = true)
    Page<FlashcardEntity> listOwned(UUID userId, UUID subjectId, UUID deckId, Pageable page);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE flashcards SET question=:question, answer=:answer, updated_at=:updatedAt, version=version+1
            WHERE id=:flashcardId AND version=:version
            """, nativeQuery = true)
    int updateVersioned(UUID flashcardId, String question, String answer, Instant updatedAt, long version);
}
