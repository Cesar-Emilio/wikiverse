package mx.edu.utez.wikiverse.dto;

import mx.edu.utez.wikiverse.model.Game;
import mx.edu.utez.wikiverse.model.Genre;
import mx.edu.utez.wikiverse.model.Platform;
import mx.edu.utez.wikiverse.model.WikiSource;
import mx.edu.utez.wikiverse.model.WikiStatus;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import mx.edu.utez.wikiverse.controller.NamedCatalogController.NamedItem;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

public final class CatalogDtos {

    private CatalogDtos() {
    }

    public record GameRequest(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 80, message = "El nombre puede tener hasta 80 caracteres")
            String name,

            @Size(max = 500, message = "La descripción puede tener hasta 500 caracteres")
            String description,

            @Size(max = 500, message = "La dirección de la portada es demasiado larga")
            @Pattern(regexp = "^$|^https://\\S+$", message = "La portada debe ser una dirección que empiece con https://")
            String coverUrl,

            @Min(value = 1970, message = "El año debe ser de 1970 en adelante")
            @Max(value = 2100, message = "El año no es válido")
            Integer releaseYear,

            Set<Long> genreIds,
            Set<Long> platformIds,
            Set<Long> curatorIds,

            @NotNull(message = "Indica si el juego está activo")
            Boolean active) {
    }

    public record AdminGame(Long id, String name, String description, String coverUrl, Integer releaseYear,
                            boolean active, List<NamedItem> genres, List<NamedItem> platforms,
                            List<NamedItem> curators, int sourceCount) {

        public static AdminGame from(Game game) {
            return new AdminGame(game.getId(), game.getName(), game.getDescription(), game.getCoverUrl(),
                    game.getReleaseYear(), game.isActive(),
                    sorted(game.getGenres().stream().map(g -> new NamedItem(g.getId(), g.getName())).toList()),
                    sorted(game.getPlatforms().stream().map(p -> new NamedItem(p.getId(), p.getName())).toList()),
                    sorted(game.getCurators().stream().map(u -> new NamedItem(u.getId(), u.getUsername())).toList()),
                    game.getSources().size());
        }
    }

    public record WikiRequest(
            @NotNull(message = "Elige el juego")
            Long gameId,

            @NotBlank(message = "La dirección de la API es obligatoria")
            @Size(max = 300, message = "La dirección es demasiado larga")
            @Pattern(regexp = "^https://\\S+/api\\.php$",
                    message = "Debe ser la dirección https de la API de la wiki, terminada en api.php")
            String apiUrl,

            @NotNull(message = "Indica si la wiki está vigente o sin mantenimiento")
            WikiStatus status,

            @NotBlank(message = "La licencia es obligatoria")
            @Size(max = 40, message = "La licencia puede tener hasta 40 caracteres")
            String license,

            @NotNull(message = "Indica si la wiki está activa")
            Boolean active) {
    }

    public record AdminWiki(Long id, Long gameId, String gameName, String apiUrl, String siteName, String host,
                            String language, WikiStatus status, String license, boolean active) {

        public static AdminWiki from(WikiSource wiki) {
            return new AdminWiki(wiki.getId(), wiki.getGame().getId(), wiki.getGame().getName(), wiki.getApiUrl(),
                    wiki.getSiteName(), wiki.getHost(), wiki.getLanguage(), wiki.getStatus(), wiki.getLicense(),
                    wiki.isActive());
        }
    }

    /** Juego como lo ven los jugadores. */
    public record GameSummary(Long id, String name, String description, String coverUrl, Integer releaseYear,
                              List<String> genres, List<String> platforms, int wikiCount, boolean followed) {

        public static GameSummary from(Game game, boolean followed) {
            return new GameSummary(game.getId(), game.getName(), game.getDescription(), game.getCoverUrl(),
                    game.getReleaseYear(),
                    game.getGenres().stream().map(Genre::getName).sorted().toList(),
                    game.getPlatforms().stream().map(Platform::getName).sorted().toList(),
                    (int) game.getSources().stream().filter(WikiSource::isActive).count(), followed);
        }
    }

    public record SourceSummary(Long id, String siteName, String host, String language, WikiStatus status,
                                String license) {

        public static SourceSummary from(WikiSource wiki) {
            return new SourceSummary(wiki.getId(), wiki.getSiteName(), wiki.getHost(), wiki.getLanguage(),
                    wiki.getStatus(), wiki.getLicense());
        }
    }

    private static List<NamedItem> sorted(List<NamedItem> items) {
        return items.stream().sorted(Comparator.comparing(NamedItem::name, String.CASE_INSENSITIVE_ORDER)).toList();
    }
}
