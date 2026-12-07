package mx.edu.utez.wikiverse.repository;

import mx.edu.utez.wikiverse.model.ForumLike;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ForumLikeRepository extends JpaRepository<ForumLike, Long> {

    boolean existsByMessageIdAndUserId(Long messageId, Long userId);

    Optional<ForumLike> findByMessageIdAndUserId(Long messageId, Long userId);

    @Query("select l.message.id from ForumLike l where l.user.id = :userId and l.message.thread.id = :threadId")
    List<Long> findLikedMessageIds(Long userId, Long threadId);

    @Modifying
    @Query("delete from ForumLike l where l.message.id = :messageId")
    void deleteByMessageId(Long messageId);

    @Modifying
    @Query("delete from ForumLike l where l.message.id in (select m.id from ForumMessage m where m.thread.id in :threadIds)")
    void deleteByThreadIds(Collection<Long> threadIds);
}
