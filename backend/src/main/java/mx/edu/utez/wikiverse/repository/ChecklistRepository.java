package mx.edu.utez.wikiverse.repository;

import mx.edu.utez.wikiverse.model.Checklist;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface ChecklistRepository extends JpaRepository<Checklist, Long> {

    List<Checklist> findByGameIdAndPublishedTrueOrderByTitleAsc(Long gameId);

    @Query("select c from Checklist c join fetch c.game where c.game.id in :gameIds order by c.game.name, c.title")
    List<Checklist> findByGameIds(Collection<Long> gameIds);
}
