package mx.edu.utez.wikiverse.repository;

import mx.edu.utez.wikiverse.model.FeaturedPage;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface FeaturedPageRepository extends JpaRepository<FeaturedPage, Long> {

    @Query("select f from FeaturedPage f join fetch f.source join fetch f.curator where f.game.id = :gameId order by f.createdAt desc")
    List<FeaturedPage> findByGameId(Long gameId);

    @Query("""
            select f from FeaturedPage f join fetch f.game join fetch f.source join fetch f.curator
            where f.game.id in :gameIds order by f.game.name, f.createdAt desc
            """)
    List<FeaturedPage> findByGameIds(Collection<Long> gameIds);
}
