package mx.edu.utez.wikiverse.controller;

import mx.edu.utez.wikiverse.model.Game;
import mx.edu.utez.wikiverse.model.WikiSource;
import mx.edu.utez.wikiverse.repository.GameRepository;
import mx.edu.utez.wikiverse.repository.WikiSourceRepository;

import jakarta.validation.Valid;
import mx.edu.utez.wikiverse.dto.CatalogDtos.AdminWiki;
import mx.edu.utez.wikiverse.dto.CatalogDtos.WikiRequest;
import mx.edu.utez.wikiverse.exception.ApiException;
import mx.edu.utez.wikiverse.repository.CachedPageRepository;
import mx.edu.utez.wikiverse.client.MediaWikiClient;
import mx.edu.utez.wikiverse.client.MediaWikiClient.SiteInfo;
import mx.edu.utez.wikiverse.exception.WikiUnavailableException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Registro de wikis. Al guardar se consulta la propia wiki para comprobar que la dirección
 * es correcta y obtener su nombre, dominio, idioma y formato de enlaces.
 */
@RestController
@RequestMapping("/api/admin/wikis")
public class AdminWikiController {

    private final WikiSourceRepository wikis;
    private final GameRepository games;
    private final CachedPageRepository cache;
    private final MediaWikiClient client;
    private final TransactionTemplate tx;

    public AdminWikiController(WikiSourceRepository wikis, GameRepository games, CachedPageRepository cache,
                               MediaWikiClient client, TransactionTemplate tx) {
        this.wikis = wikis;
        this.games = games;
        this.cache = cache;
        this.client = client;
        this.tx = tx;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<AdminWiki> list() {
        return wikis.findAllWithGame().stream().map(AdminWiki::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminWiki create(@Valid @RequestBody WikiRequest request) {
        String apiUrl = request.apiUrl().trim();
        if (wikis.existsByApiUrlIgnoreCase(apiUrl)) {
            throw ApiException.conflict("Esa wiki ya está registrada");
        }
        SiteInfo info = fetchSiteInfo(apiUrl);
        return tx.execute(status -> {
            WikiSource wiki = new WikiSource();
            apply(wiki, request, apiUrl, info);
            return AdminWiki.from(wikis.save(wiki));
        });
    }

    @PutMapping("/{id}")
    public AdminWiki update(@PathVariable Long id, @Valid @RequestBody WikiRequest request) {
        String apiUrl = request.apiUrl().trim();
        WikiSource current = wikis.findById(id).orElseThrow(() -> ApiException.notFound("La wiki no existe"));
        if (wikis.existsByApiUrlIgnoreCaseAndIdNot(apiUrl, id)) {
            throw ApiException.conflict("Esa wiki ya está registrada");
        }
        // Solo se vuelve a consultar la wiki si cambió la dirección
        SiteInfo info = current.getApiUrl().equalsIgnoreCase(apiUrl) ? null : fetchSiteInfo(apiUrl);
        return tx.execute(status -> {
            WikiSource wiki = wikis.findById(id).orElseThrow(() -> ApiException.notFound("La wiki no existe"));
            if (info != null) {
                cache.deleteBySourceId(id);
            }
            apply(wiki, request, apiUrl, info);
            return AdminWiki.from(wiki);
        });
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        if (!wikis.existsById(id)) {
            throw ApiException.notFound("La wiki no existe");
        }
        tx.executeWithoutResult(status -> {
            cache.deleteBySourceId(id);
            wikis.deleteById(id);
        });
    }

    private SiteInfo fetchSiteInfo(String apiUrl) {
        try {
            return client.siteInfo(apiUrl);
        } catch (WikiUnavailableException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "No se pudo conectar con esa wiki. Revisa que la dirección termine en api.php y que la wiki esté en línea.");
        }
    }

    private void apply(WikiSource wiki, WikiRequest request, String apiUrl, SiteInfo info) {
        Game game = games.findById(request.gameId()).orElseThrow(() -> ApiException.notFound("El juego no existe"));
        wiki.setGame(game);
        wiki.setApiUrl(apiUrl);
        wiki.setStatus(request.status());
        wiki.setLicense(request.license().trim());
        wiki.setActive(request.active());
        if (info != null) {
            wiki.setSiteName(info.siteName());
            wiki.setServerUrl(info.serverUrl());
            wiki.setArticlePath(info.articlePath());
            wiki.setLanguage(info.language());
        }
    }
}
