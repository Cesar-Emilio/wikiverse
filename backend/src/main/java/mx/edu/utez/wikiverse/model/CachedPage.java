package mx.edu.utez.wikiverse.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import mx.edu.utez.wikiverse.model.WikiSource;

import java.time.Instant;

/** Copia ya limpia de una página, para no consultar la wiki en cada visita. */
@Entity
@Table(name = "cached_pages", uniqueConstraints = @UniqueConstraint(columnNames = {"source_id", "title"}))
public class CachedPage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "source_id")
    private WikiSource source;

    /** Título solicitado (puede ser una redirección). */
    @Column(nullable = false, length = 255)
    private String title;

    @Column(name = "resolved_title", nullable = false, length = 255)
    private String resolvedTitle;

    @Column(name = "display_title", nullable = false, length = 255)
    private String displayTitle;

    // MEDIUMTEXT en MySQL (hasta 16 MB): sin longitud, Hibernate crea un TINYTEXT de 255 bytes
    @Lob
    @Column(nullable = false, length = 16_777_215)
    private String html;

    /** Imagen principal de la página (la del cuadro de información, si tiene). */
    @Column(name = "image_url", length = 1000)
    private String imageUrl;

    @Column(name = "fetched_at", nullable = false)
    private Instant fetchedAt;

    protected CachedPage() {
    }

    public CachedPage(WikiSource source, String title) {
        this.source = source;
        this.title = title;
    }

    public void update(String resolvedTitle, String displayTitle, String html, String imageUrl) {
        this.resolvedTitle = resolvedTitle;
        this.displayTitle = displayTitle;
        this.html = html;
        this.imageUrl = imageUrl;
        this.fetchedAt = Instant.now();
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public String getResolvedTitle() {
        return resolvedTitle;
    }

    public String getDisplayTitle() {
        return displayTitle;
    }

    public String getHtml() {
        return html;
    }

    public Instant getFetchedAt() {
        return fetchedAt;
    }
}
