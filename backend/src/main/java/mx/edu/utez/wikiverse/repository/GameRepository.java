package mx.edu.utez.wikiverse.repository;

import mx.edu.utez.wikiverse.model.Game;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface GameRepository extends JpaRepository<Game, Long> {

    List<Game> findAllByOrderByNameAsc();

    List<Game> findByActiveTrueOrderByNameAsc();

    @Query("select g from Game g join g.curators c where c.id = :userId and g.active = true order by g.name")
    List<Game> findActiveCuratedBy(Long userId);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    boolean existsByPlatformsId(Long platformId);

    boolean existsByGenresId(Long genreId);
}
