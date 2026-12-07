package mx.edu.utez.wikiverse.repository;

import mx.edu.utez.wikiverse.model.SavedPage;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface SavedPageRepository extends JpaRepository<SavedPage, Long> {

    @Query("""
            select s from SavedPage s join fetch s.source w join fetch w.game
            where s.user.id = :userId order by s.savedAt desc
            """)
    List<SavedPage> findByUserIdWithSource(Long userId);

    Optional<SavedPage> findByUserIdAndSourceIdAndTitle(Long userId, Long sourceId, String title);
}
