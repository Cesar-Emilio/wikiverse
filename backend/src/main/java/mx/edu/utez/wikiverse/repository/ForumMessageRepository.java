package mx.edu.utez.wikiverse.repository;

import mx.edu.utez.wikiverse.model.ForumMessage;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ForumMessageRepository extends JpaRepository<ForumMessage, Long> {

    @Query("""
            select m from ForumMessage m join fetch m.author
            where m.thread.id = :threadId order by m.createdAt asc, m.id asc
            """)
    List<ForumMessage> findByThread(Long threadId);

    @Query("""
            select m from ForumMessage m join fetch m.thread t join fetch t.game join fetch m.author
            where m.id = :id
            """)
    Optional<ForumMessage> findWithThread(Long id);

    @Query("""
            select m from ForumMessage m join fetch m.thread
            where m.author.id = :authorId order by m.id asc
            """)
    List<ForumMessage> findByAuthor(Long authorId);

    Optional<ForumMessage> findFirstByThreadIdOrderByCreatedAtAscIdAsc(Long threadId);

    Optional<ForumMessage> findFirstByThreadIdOrderByCreatedAtDescIdDesc(Long threadId);

    @Modifying
    @Query("delete from ForumMessage m where m.thread.id in :threadIds")
    void deleteByThreadIds(Collection<Long> threadIds);
}
