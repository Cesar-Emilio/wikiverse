package mx.edu.utez.wikiverse.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Una wiki basada en MediaWiki de la que Wikiverse consulta páginas. */
@Entity
@Table(name = "wiki_sources")
public class WikiSource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id")
    private Game game;

    @Column(name = "api_url", nullable = false, unique = true, length = 300)
    private String apiUrl;

    /** Los siguientes datos se obtienen de la propia wiki al registrarla. */
    @Column(name = "site_name", nullable = false, length = 120)
    private String siteName;

    @Column(name = "server_url", nullable = false, length = 200)
    private String serverUrl;

    @Column(name = "article_path", nullable = false, length = 100)
    private String articlePath;

    @Column(nullable = false, length = 10)
    private String language;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private WikiStatus status;

    @Column(nullable = false, length = 40)
    private String license;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() {
        return id;
    }

    public Game getGame() {
        return game;
    }

    public void setGame(Game game) {
        this.game = game;
    }

    public String getApiUrl() {
        return apiUrl;
    }

    public void setApiUrl(String apiUrl) {
        this.apiUrl = apiUrl;
    }

    public String getSiteName() {
        return siteName;
    }

    public void setSiteName(String siteName) {
        this.siteName = siteName;
    }

    public String getServerUrl() {
        return serverUrl;
    }

    public void setServerUrl(String serverUrl) {
        this.serverUrl = serverUrl;
    }

    public String getArticlePath() {
        return articlePath;
    }

    public void setArticlePath(String articlePath) {
        this.articlePath = articlePath;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public WikiStatus getStatus() {
        return status;
    }

    public void setStatus(WikiStatus status) {
        this.status = status;
    }

    public String getLicense() {
        return license;
    }

    public void setLicense(String license) {
        this.license = license;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    /** Dominio de la wiki sin el protocolo, para mostrarlo en la interfaz. */
    public String getHost() {
        return serverUrl.replaceFirst("^https?://", "");
    }

    /** Dirección de la página original en la wiki, para la atribución. */
    public String pageUrl(String title) {
        String encoded = URLEncoder.encode(title.replace(' ', '_'), StandardCharsets.UTF_8)
                .replace("%2F", "/").replace("%3A", ":");
        return serverUrl + articlePath.replace("$1", encoded);
    }
}
