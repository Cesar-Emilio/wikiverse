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
import mx.edu.utez.wikiverse.model.User;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;

/** Mensaje de un tema del foro. Se guarda como texto plano: nunca se interpreta como HTML. */
@Entity
@Table(name = "forum_messages", indexes = @Index(columnList = "thread_id, created_at"))
public class ForumMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "thread_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private ForumThread thread;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id")
    private User author;

    @Column(nullable = false, length = 1000)
    private String body;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "like_count", nullable = false)
    private int likeCount;

    protected ForumMessage() {
    }

    public ForumMessage(ForumThread thread, User author, String body) {
        this.thread = thread;
        this.author = author;
        this.body = body;
        this.createdAt = Instant.now();
    }

    public void liked() {
        likeCount++;
        thread.liked();
    }

    public void unliked() {
        likeCount = Math.max(0, likeCount - 1);
        thread.unliked();
    }

    public Long getId() {
        return id;
    }

    public ForumThread getThread() {
        return thread;
    }

    public User getAuthor() {
        return author;
    }

    public String getBody() {
        return body;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public int getLikeCount() {
        return likeCount;
    }
}
