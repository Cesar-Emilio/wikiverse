package mx.edu.utez.wikiverse.model;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import mx.edu.utez.wikiverse.model.User;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/** «Me gusta» de una persona a un mensaje; solo puede haber uno por persona. */
@Entity
@Table(name = "forum_likes", uniqueConstraints = @UniqueConstraint(columnNames = {"message_id", "user_id"}))
public class ForumLike {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "message_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private ForumMessage message;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    protected ForumLike() {
    }

    public ForumLike(ForumMessage message, User user) {
        this.message = message;
        this.user = user;
    }

    public Long getId() {
        return id;
    }
}
