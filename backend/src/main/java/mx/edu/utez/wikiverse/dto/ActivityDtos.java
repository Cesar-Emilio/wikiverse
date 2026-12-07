package mx.edu.utez.wikiverse.dto;

import mx.edu.utez.wikiverse.model.ReadingHistory;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import mx.edu.utez.wikiverse.model.Game;
import mx.edu.utez.wikiverse.model.WikiSource;

import java.time.Instant;
import java.util.List;

public final class ActivityDtos {

    private ActivityDtos() {
    }

    public record VisitRequest(
            @NotNull(message = "Falta la wiki") Long sourceId,
            @NotBlank(message = "Falta el título")
            @Size(max = 255, message = "El título es demasiado largo") String title) {
    }

    /** Página del historial con su imagen y el juego al que pertenece. */
    public record HistoryItem(Long id, Long sourceId, String siteName, Long gameId, String gameName,
                              String gameCoverUrl, String title, String displayTitle, String imageUrl,
                              Instant viewedAt) {

        public static HistoryItem from(ReadingHistory entry) {
            WikiSource source = entry.getSource();
            Game game = source.getGame();
            return new HistoryItem(entry.getId(), source.getId(), source.getSiteName(), game.getId(), game.getName(),
                    game.getCoverUrl(), entry.getTitle(), entry.getDisplayTitle(), entry.getImageUrl(),
                    entry.getViewedAt());
        }
    }

    /**
     * Recomendaciones del inicio. {@code personalized} indica si se basan en los juegos que
     * sigue o lee el usuario; si es falso son sugerencias generales para empezar.
     */
    public record Recommendations(boolean personalized, List<PageRecommendation> pages,
                                  List<ContentRecommendation> content, List<GameRecommendation> games) {
    }

    public record PageRecommendation(Long sourceId, String siteName, Long gameId, String gameName,
                                     String gameCoverUrl, String title, String note, String imageUrl,
                                     String reason) {
    }

    /** Guía o checklist publicada; {@code kind} es GUIA o CHECKLIST. */
    public record ContentRecommendation(String kind, Long id, String title, String summary, Long gameId,
                                        String gameName, String gameCoverUrl, String detail) {
    }

    public record GameRecommendation(Long id, String name, String coverUrl, List<String> genres, String reason) {
    }
}
