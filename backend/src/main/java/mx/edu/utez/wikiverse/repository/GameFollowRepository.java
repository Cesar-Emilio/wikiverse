package mx.edu.utez.wikiverse.repository;

import mx.edu.utez.wikiverse.model.GameFollow;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface GameFollowRepository extends JpaRepository<GameFollow, Long> {

    @Query("select f.game.id from GameFollow f where f.user.id = :userId")
    Set<Long> findGameIdsByUserId(Long userId);

    @Query("select f from GameFollow f join fetch f.game g where f.user.id = :userId and g.active = true order by g.name")
    List<GameFollow> findActiveByUserId(Long userId);

    Optional<GameFollow> findByUserIdAndGameId(Long userId, Long gameId);
}
