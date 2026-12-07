package mx.edu.utez.wikiverse.curation;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import mx.edu.utez.wikiverse.user.User;

import java.time.Instant;

/** Elemento de checklist que un usuario ya completó. */
@Entity
@Table(name = "checklist_progress", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "item_id"}))
public class ChecklistProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id")
    private ChecklistItem item;

    @Column(name = "done_at", nullable = false)
    private Instant doneAt = Instant.now();

    protected ChecklistProgress() {
    }

    public ChecklistProgress(User user, ChecklistItem item) {
        this.user = user;
        this.item = item;
    }
}
