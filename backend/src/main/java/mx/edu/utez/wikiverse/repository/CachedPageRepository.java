package mx.edu.utez.wikiverse.repository;

import mx.edu.utez.wikiverse.model.CachedPage;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface CachedPageRepository extends JpaRepository<CachedPage, Long> {

    Optional<CachedPage> findBySourceIdAndTitle(Long sourceId, String title);

    @Modifying
    @Query("delete from CachedPage c where c.source.id = :sourceId")
    void deleteBySourceId(Long sourceId);
}
