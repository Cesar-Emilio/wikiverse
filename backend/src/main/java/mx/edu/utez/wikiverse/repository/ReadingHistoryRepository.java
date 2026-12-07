package mx.edu.utez.wikiverse.repository;

import mx.edu.utez.wikiverse.model.ReadingHistory;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReadingHistoryRepository extends JpaRepository<ReadingHistory, Long> {

    Optional<ReadingHistory> findByUserIdAndSourceIdAndTitle(Long userId, Long sourceId, String title);

    @Query("""
            select h from ReadingHistory h join fetch h.source s join fetch s.game g
            where h.user.id = :userId and s.active = true and g.active = true
            order by h.viewedAt desc
            """)
    List<ReadingHistory> findRecent(Long userId, Pageable page);

    @Query("select h.id from ReadingHistory h where h.user.id = :userId order by h.viewedAt desc")
    List<Long> findIdsNewestFirst(Long userId);

    @Modifying
    @Query("delete from ReadingHistory h where h.id in :ids")
    void deleteByIds(Collection<Long> ids);

    @Modifying
    @Query("delete from ReadingHistory h where h.user.id = :userId")
    void deleteByUserId(Long userId);
}
