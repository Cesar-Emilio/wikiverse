package mx.edu.utez.wikiverse.model;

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
import mx.edu.utez.wikiverse.model.Game;
import mx.edu.utez.wikiverse.model.User;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;

/**
 * Tema del foro. Vive mientras reciba mensajes: si pasa el tiempo de vida sin ninguno nuevo,
 * se elimina junto con sus mensajes. Los contadores se guardan aquí para ordenar por popularidad.
 */
@Entity
@Table(name = "forum_threads", indexes = @Index(columnList = "last_activity_at"))
public class ForumThread {

    private static final int PREVIEW_LENGTH = 160;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Si se elimina el juego, sus temas se van con él
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Game game;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id")
    private User author;

    @Column(nullable = false, length = 80)
    private String title;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "last_activity_at", nullable = false)
    private Instant lastActivityAt;

    @Column(name = "message_count", nullable = false)
    private int messageCount;

    @Column(name = "like_count", nullable = false)
    private int likeCount;

    @Column(name = "last_author", nullable = false, length = 40)
    private String lastAuthor;

    @Column(name = "last_preview", nullable = false, length = PREVIEW_LENGTH)
    private String lastPreview;

    protected ForumThread() {
    }

    public ForumThread(Game game, User author, String title) {
        this.game = game;
        this.author = author;
        this.title = title;
        this.createdAt = Instant.now();
        this.lastActivityAt = createdAt;
        this.lastAuthor = author.getUsername();
        this.lastPreview = "";
    }

    /** Un mensaje nuevo reinicia el tiempo de vida del tema. */
    public void messagePosted(ForumMessage message) {
        messageCount++;
        lastActivityAt = message.getCreatedAt();
        lastAuthor = message.getAuthor().getUsername();
        lastPreview = preview(message.getBody());
    }

    public void messageRemoved(ForumMessage message) {
        messageCount = Math.max(0, messageCount - 1);
        likeCount = Math.max(0, likeCount - message.getLikeCount());
    }

    /** Después de borrar un mensaje, el resumen muestra el último que queda. */
    public void previewFrom(ForumMessage last) {
        lastAuthor = last.getAuthor().getUsername();
        lastPreview = preview(last.getBody());
    }

    public void liked() {
        likeCount++;
    }

    public void unliked() {
        likeCount = Math.max(0, likeCount - 1);
    }

    /** Popularidad: cuántos mensajes y «me gusta» ha reunido. */
    public int getPopularity() {
        return messageCount + likeCount;
    }

    private static String preview(String body) {
        String flat = body.replaceAll("\\s+", " ").strip();
        return flat.length() <= PREVIEW_LENGTH ? flat : flat.substring(0, PREVIEW_LENGTH - 1) + "…";
    }

    public Long getId() {
        return id;
    }

    public Game getGame() {
        return game;
    }

    public User getAuthor() {
        return author;
    }

    public String getTitle() {
        return title;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getLastActivityAt() {
        return lastActivityAt;
    }

    public int getMessageCount() {
        return messageCount;
    }

    public int getLikeCount() {
        return likeCount;
    }

    public String getLastAuthor() {
        return lastAuthor;
    }

    public String getLastPreview() {
        return lastPreview;
    }
}
