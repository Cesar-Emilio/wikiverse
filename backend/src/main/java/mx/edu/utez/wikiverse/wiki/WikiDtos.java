package mx.edu.utez.wikiverse.wiki;

import mx.edu.utez.wikiverse.catalog.WikiStatus;

import java.time.Instant;
import java.util.List;

public final class WikiDtos {

    private WikiDtos() {
    }

    public record SearchResponse(String query, List<SourceResults> sources) {
    }

    /** Resultados de una wiki; si no respondió, {@code error} trae el motivo. */
    public record SourceResults(Long sourceId, String siteName, String host, String language,
                                Long gameId, String gameName, List<Result> results, String error) {
    }

    public record Result(String title, String snippet) {
    }

    public record PageResponse(Long sourceId, String siteName, String host, WikiStatus status, String license,
                               Long gameId, String gameName, String title, String displayTitle,
                               String html, String imageUrl, String originalUrl, Instant fetchedAt) {
    }
}
