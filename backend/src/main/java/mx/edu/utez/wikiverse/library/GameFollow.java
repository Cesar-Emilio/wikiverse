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
import mx.edu.utez.wikiverse.catalog.Game;
import mx.edu.utez.wikiverse.user.User;

import java.time.Instant;

/** Juego que un usuario sigue para tenerlo a la mano en su inicio. */
@Entity
@Table(name = "game_follows", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "game_id"}))
public class GameFollow {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id")
    private Game game;

    @Column(name = "followed_at", nullable = false)
    private Instant followedAt = Instant.now();

    protected GameFollow() {
    }

    public GameFollow(User user, Game game) {
        this.user = user;
        this.game = game;
    }

    public Game getGame() {
        return game;
    }
}
