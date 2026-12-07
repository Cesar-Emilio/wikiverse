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
import mx.edu.utez.wikiverse.catalog.Game;
import mx.edu.utez.wikiverse.catalog.WikiSource;
import mx.edu.utez.wikiverse.user.User;

import java.time.Instant;

/** Página que un curador recomienda en la ficha del juego. */
@Entity
@Table(name = "featured_pages")
public class FeaturedPage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id")
    private Game game;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "source_id")
    private WikiSource source;

    @Column(name = "page_title", nullable = false, length = 255)
    private String pageTitle;

    @Column(length = 300)
    private String note;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "curator_id")
    private User curator;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected FeaturedPage() {
    }

    public FeaturedPage(Game game, WikiSource source, String pageTitle, String note, User curator) {
        this.game = game;
        this.source = source;
        this.pageTitle = pageTitle;
        this.note = note;
        this.curator = curator;
    }

    public Long getId() {
        return id;
    }

    public Game getGame() {
        return game;
    }

    public WikiSource getSource() {
        return source;
    }

    public String getPageTitle() {
        return pageTitle;
    }

    public String getNote() {
        return note;
    }

    public User getCurator() {
        return curator;
    }
}
