package mx.edu.utez.wikiverse.repository;

import mx.edu.utez.wikiverse.model.Guide;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface GuideRepository extends JpaRepository<Guide, Long> {

    List<Guide> findByGameIdAndPublishedTrueOrderByTitleAsc(Long gameId);

    @Query("select g from Guide g join fetch g.game where g.game.id in :gameIds order by g.game.name, g.title")
    List<Guide> findByGameIds(Collection<Long> gameIds);
}
