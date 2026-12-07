package mx.edu.utez.wikiverse.repository;

import mx.edu.utez.wikiverse.model.ForumBan;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ForumBanRepository extends JpaRepository<ForumBan, Long> {

    Optional<ForumBan> findByUserId(Long userId);

    /** Suspensiones vigentes: permanentes o que aún no terminan. */
    @Query("""
            select b from ForumBan b join fetch b.user join fetch b.moderator
            where b.expiresAt is null or b.expiresAt > :now
            order by b.createdAt desc
            """)
    List<ForumBan> findActive(Instant now);

    @Modifying
    @Query("delete from ForumBan b where b.expiresAt is not null and b.expiresAt <= :now")
    int deleteExpired(Instant now);
}
