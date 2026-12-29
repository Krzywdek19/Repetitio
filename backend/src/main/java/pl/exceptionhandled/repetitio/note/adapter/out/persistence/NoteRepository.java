package pl.exceptionhandled.repetitio.note.adapter.out.persistence;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface NoteRepository extends JpaRepository<NoteEntity, UUID> {
    @Query(value = "SELECT n.* FROM notes n JOIN subjects s ON s.id=n.subject_id WHERE n.id=:noteId AND s.user_id=:userId", nativeQuery = true)
    Optional<NoteEntity> findOwned(UUID noteId, UUID userId);

    @Query(value = "SELECT n.* FROM notes n JOIN subjects s ON s.id=n.subject_id WHERE s.user_id=:userId AND n.subject_id=:subjectId ORDER BY n.id",
            countQuery = "SELECT count(*) FROM notes n JOIN subjects s ON s.id=n.subject_id WHERE s.user_id=:userId AND n.subject_id=:subjectId",
            nativeQuery = true)
    Page<NoteEntity> listOwned(UUID userId, UUID subjectId, Pageable page);

    @Query(value = """
            SELECT n.* FROM notes n JOIN subjects s ON s.id=n.subject_id
            WHERE s.user_id=:userId AND (strpos(lower(n.title),lower(:query))>0 OR strpos(lower(n.search_text),lower(:query))>0)
            ORDER BY n.id
            """, countQuery = """
            SELECT count(*) FROM notes n JOIN subjects s ON s.id=n.subject_id
            WHERE s.user_id=:userId AND (strpos(lower(n.title),lower(:query))>0 OR strpos(lower(n.search_text),lower(:query))>0)
            """, nativeQuery = true)
    Page<NoteEntity> searchOwned(UUID userId, String query, Pageable page);

    @Query(value = """
            SELECT count(*) FROM notes n JOIN subjects s ON s.id=n.subject_id
            WHERE s.user_id=:userId AND n.subject_id=:subjectId AND n.id IN (:noteIds)
            """, nativeQuery = true)
    long countSources(UUID userId, UUID subjectId, Set<UUID> noteIds);

    @Modifying
    @Query(value = "DELETE FROM flashcard_sources WHERE note_id=:noteId", nativeQuery = true)
    void detachSources(UUID noteId);
}
