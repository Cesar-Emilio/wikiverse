package mx.edu.utez.wikiverse.repository;

import mx.edu.utez.wikiverse.model.WikiSource;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface WikiSourceRepository extends JpaRepository<WikiSource, Long> {

    @Query("select w from WikiSource w join fetch w.game g order by g.name, w.status desc, w.siteName")
    List<WikiSource> findAllWithGame();

    /** Wikis en las que se busca: solo las vigentes y activas de juegos activos. */
    @Query("""
            select w from WikiSource w join fetch w.game g
            where w.active = true and g.active = true and w.status = mx.edu.utez.wikiverse.model.WikiStatus.VIGENTE
              and (:gameId is null or g.id = :gameId)
            order by g.name, w.siteName
            """)
    List<WikiSource> findSearchable(Long gameId);

    boolean existsByApiUrlIgnoreCase(String apiUrl);

    boolean existsByApiUrlIgnoreCaseAndIdNot(String apiUrl, Long id);

    boolean existsByGameId(Long gameId);
}
