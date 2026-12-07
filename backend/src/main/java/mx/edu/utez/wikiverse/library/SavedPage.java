package mx.edu.utez.wikiverse.library;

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
import mx.edu.utez.wikiverse.catalog.WikiSource;
import mx.edu.utez.wikiverse.user.User;

import java.time.Instant;

/** Página que el usuario guardó para volver a leerla, también sin conexión. */
@Entity
@Table(name = "saved_pages", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "source_id", "title"}))
public class SavedPage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "source_id")
    private WikiSource source;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(name = "saved_at", nullable = false)
    private Instant savedAt = Instant.now();

    protected SavedPage() {
    }

    public SavedPage(User user, WikiSource source, String title) {
        this.user = user;
        this.source = source;
        this.title = title;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public WikiSource getSource() {
        return source;
    }

    public String getTitle() {
        return title;
    }

    public Instant getSavedAt() {
        return savedAt;
    }
}
