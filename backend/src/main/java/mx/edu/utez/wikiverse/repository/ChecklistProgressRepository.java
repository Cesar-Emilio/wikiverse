package mx.edu.utez.wikiverse.repository;

import mx.edu.utez.wikiverse.model.ChecklistProgress;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;

public interface ChecklistProgressRepository extends JpaRepository<ChecklistProgress, Long> {

    @Query("select p.item.id from ChecklistProgress p where p.user.id = :userId and p.item.id in :itemIds")
    Set<Long> findDoneItemIds(Long userId, Collection<Long> itemIds);

    Optional<ChecklistProgress> findByUserIdAndItemId(Long userId, Long itemId);

    @Modifying
    @Query("delete from ChecklistProgress p where p.item.id in :itemIds")
    void deleteByItemIds(Collection<Long> itemIds);
}
