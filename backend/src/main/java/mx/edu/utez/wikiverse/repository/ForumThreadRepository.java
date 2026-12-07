package mx.edu.utez.wikiverse.repository;

import mx.edu.utez.wikiverse.model.ForumThread;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ForumThreadRepository extends JpaRepository<ForumThread, Long> {

    /** Temas vivos (con actividad después de {@code cutoff}), del más reciente al más antiguo. */
    @Query("""
            select t from ForumThread t join fetch t.game g join fetch t.author
            where t.lastActivityAt > :cutoff and (:gameId is null or g.id = :gameId)
            order by t.lastActivityAt desc
            """)
    List<ForumThread> findAlive(Instant cutoff, Long gameId);

    @Query("""
            select t from ForumThread t join fetch t.game join fetch t.author
            where t.id = :id and t.lastActivityAt > :cutoff
            """)
    Optional<ForumThread> findAlive(Long id, Instant cutoff);

    long countByLastActivityAtAfter(Instant cutoff);

    long countByAuthorIdAndLastActivityAtAfter(Long authorId, Instant cutoff);

    /** Cola de salida: primero los menos populares y, entre ellos, los que llevan más tiempo sin mensajes. */
    @Query("""
            select t from ForumThread t where t.lastActivityAt > :cutoff
            order by (t.messageCount + t.likeCount) asc, t.lastActivityAt asc
            """)
    List<ForumThread> findLeastPopular(Instant cutoff, Pageable pageable);

    @Query("select t.id from ForumThread t where t.author.id = :authorId")
    List<Long> findIdsByAuthor(Long authorId);

    @Query("select t.id from ForumThread t where t.lastActivityAt <= :cutoff")
    List<Long> findExpiredIds(Instant cutoff);

    @Modifying
    @Query("delete from ForumThread t where t.id in :ids")
    void deleteByIds(Collection<Long> ids);
}
