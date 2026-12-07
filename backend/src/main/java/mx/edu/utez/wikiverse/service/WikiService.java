package mx.edu.utez.wikiverse.service;

import mx.edu.utez.wikiverse.client.MediaWikiClient;
import mx.edu.utez.wikiverse.client.WikiHtmlSanitizer;
import mx.edu.utez.wikiverse.exception.WikiUnavailableException;
import mx.edu.utez.wikiverse.model.CachedPage;
import mx.edu.utez.wikiverse.repository.CachedPageRepository;

import mx.edu.utez.wikiverse.model.WikiSource;
import mx.edu.utez.wikiverse.repository.WikiSourceRepository;
import mx.edu.utez.wikiverse.exception.ApiException;
import mx.edu.utez.wikiverse.dto.WikiDtos.PageResponse;
import mx.edu.utez.wikiverse.dto.WikiDtos.Result;
import mx.edu.utez.wikiverse.dto.WikiDtos.SearchResponse;
import mx.edu.utez.wikiverse.dto.WikiDtos.SourceResults;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

@Service
public class WikiService {

    public static final int DEFAULT_RESULTS_PER_WIKI = 6;
    public static final int MAX_RESULTS_PER_WIKI = 20;
    private static final int MAX_WIKIS_PER_SEARCH = 30;
    private static final Duration CACHE_TTL = Duration.ofHours(12);

    private final WikiSourceRepository sources;
    private final CachedPageRepository cache;
    private final MediaWikiClient client;
    private final WikiHtmlSanitizer sanitizer;
    private final TransactionTemplate tx;

    public WikiService(WikiSourceRepository sources, CachedPageRepository cache, MediaWikiClient client,
                       WikiHtmlSanitizer sanitizer, TransactionTemplate tx) {
        this.sources = sources;
        this.cache = cache;
        this.client = client;
        this.sanitizer = sanitizer;
        this.tx = tx;
    }

    /**
     * Busca al mismo tiempo en las wikis vigentes de los juegos elegidos (en todas si no se elige ninguno).
     * Con {@code titleOnly} solo cuentan las páginas cuyo título coincide; si no, también su contenido.
     */
    public SearchResponse search(String query, Collection<Long> gameIds, boolean titleOnly, int limit) {
        Set<Long> games = gameIds == null ? Set.of() : Set.copyOf(gameIds);
        List<WikiSource> targets = sources.findSearchable(null).stream()
                .filter(source -> games.isEmpty() || games.contains(source.getGame().getId()))
                .limit(MAX_WIKIS_PER_SEARCH)
                .toList();
        // CirrusSearch (Fandom, wiki.gg y la mayoría de las wikis grandes) entiende el prefijo intitle:
        String wikiQuery = titleOnly ? "intitle:" + query : query;
        int perWiki = Math.clamp(limit, 1, MAX_RESULTS_PER_WIKI);
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<SourceResults>> futures = targets.stream()
                    .map(source -> executor.submit(() -> searchOne(source, wikiQuery, perWiki)))
                    .toList();
            List<SourceResults> results = futures.stream().map(WikiService::await).toList();
            return new SearchResponse(query, results);
        }
    }

    private SourceResults searchOne(WikiSource source, String query, int limit) {
        try {
            List<Result> hits = client.search(source.getApiUrl(), query, limit).stream()
                    .map(hit -> new Result(hit.title(), sanitizer.toText(hit.snippetHtml())))
                    .toList();
            return results(source, hits, null);
        } catch (WikiUnavailableException ex) {
            return results(source, List.of(), "Esta wiki no respondió. Intenta de nuevo en un momento.");
        }
    }

    private static SourceResults results(WikiSource source, List<Result> hits, String error) {
        return new SourceResults(source.getId(), source.getSiteName(), source.getHost(), source.getLanguage(),
                source.getGame().getId(), source.getGame().getName(), hits, error);
    }

    private static SourceResults await(Future<SourceResults> future) {
        try {
            return future.get();
        } catch (Exception ex) {
            throw new IllegalStateException("Falló la búsqueda en una wiki", ex);
        }
    }

    /** Devuelve una página limpia; usa la copia guardada si tiene menos de 12 horas. */
    public PageResponse page(Long sourceId, String title) {
        WikiSource source = tx.execute(status -> sources.findById(sourceId)
                .filter(WikiSource::isActive)
                .map(found -> {
                    found.getGame().getName(); // inicializa el juego dentro de la transacción
                    return found;
                })
                .orElseThrow(() -> ApiException.notFound("La wiki no existe o está desactivada")));
        String normalized = title.trim().replace('_', ' ');

        CachedPage cached = tx.execute(status -> cache.findBySourceIdAndTitle(sourceId, normalized).orElse(null));
        if (cached != null && cached.getFetchedAt().isAfter(Instant.now().minus(CACHE_TTL))) {
            return response(source, cached);
        }

        MediaWikiClient.ParsedPage parsed;
        try {
            parsed = client.parse(source.getApiUrl(), normalized);
        } catch (WikiUnavailableException ex) {
            if (ex.isNotFound()) {
                throw ApiException.notFound("Esa página no existe en " + source.getSiteName());
            }
            if (cached != null) {
                return response(source, cached); // la wiki falló: se usa la copia aunque sea antigua
            }
            throw new ApiException(HttpStatus.BAD_GATEWAY, source.getSiteName() + " no respondió. Intenta de nuevo en un momento.");
        }

        String html = sanitizer.sanitize(parsed.html(), source);
        String displayTitle = sanitizer.toText(parsed.displayTitle());
        CachedPage saved = tx.execute(status -> {
            CachedPage page = cache.findBySourceIdAndTitle(sourceId, normalized)
                    .orElseGet(() -> new CachedPage(source, normalized));
            page.update(parsed.title(), displayTitle.isBlank() ? parsed.title() : displayTitle, html,
                    sanitizer.mainImage(html));
            return cache.save(page);
        });
        return response(source, saved);
    }

    /** Imagen principal de una página que ya se consultó antes, sin llamar a la wiki. */
    public String cachedImage(Long sourceId, String title) {
        String normalized = title.trim().replace('_', ' ');
        return tx.execute(status -> cache.findBySourceIdAndTitle(sourceId, normalized)
                .map(CachedPage::getImageUrl)
                .orElse(null));
    }

    private PageResponse response(WikiSource source, CachedPage page) {
        return new PageResponse(source.getId(), source.getSiteName(), source.getHost(), source.getStatus(),
                source.getLicense(), source.getGame().getId(), source.getGame().getName(),
                page.getResolvedTitle(), page.getDisplayTitle(), page.getHtml(), page.getImageUrl(),
                source.pageUrl(page.getResolvedTitle()), page.getFetchedAt());
    }
}
