package mx.edu.utez.wikiverse.activity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import mx.edu.utez.wikiverse.catalog.WikiSource;
import mx.edu.utez.wikiverse.user.User;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;

/** Página que el usuario abrió en el lector. Si la vuelve a abrir solo se actualiza la fecha. */
@Entity
@Table(name = "reading_history",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "source_id", "title"}),
        indexes = @Index(columnList = "user_id, viewed_at"))
public class ReadingHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    // El historial no impide eliminar una wiki: sus registros se borran con ella
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "source_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private WikiSource source;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(name = "display_title", nullable = false, length = 255)
    private String displayTitle;

    @Column(name = "image_url", length = 1000)
    private String imageUrl;

    @Column(name = "viewed_at", nullable = false)
    private Instant viewedAt;

    protected ReadingHistory() {
    }

    public ReadingHistory(User user, WikiSource source, String title) {
        this.user = user;
        this.source = source;
        this.title = title;
    }

    public void visit(String displayTitle, String imageUrl) {
        this.displayTitle = displayTitle;
        this.imageUrl = imageUrl;
        this.viewedAt = Instant.now();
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

    public String getDisplayTitle() {
        return displayTitle;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public Instant getViewedAt() {
        return viewedAt;
    }
}
