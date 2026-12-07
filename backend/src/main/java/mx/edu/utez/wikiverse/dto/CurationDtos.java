package mx.edu.utez.wikiverse.dto;

import mx.edu.utez.wikiverse.model.Checklist;
import mx.edu.utez.wikiverse.model.FeaturedPage;
import mx.edu.utez.wikiverse.model.Guide;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import mx.edu.utez.wikiverse.dto.CatalogDtos.SourceSummary;
import mx.edu.utez.wikiverse.model.Game;

import java.time.Instant;
import java.util.List;
import java.util.Set;

public final class CurationDtos {

    private CurationDtos() {
    }

    // ---- Solicitudes del curador ----

    public record GuideRequest(
            @NotNull(message = "Elige el juego") Long gameId,
            @NotBlank(message = "El título es obligatorio")
            @Size(max = 120, message = "El título puede tener hasta 120 caracteres") String title,
            @Size(max = 500, message = "El resumen puede tener hasta 500 caracteres") String summary,
            @NotNull(message = "Indica si la guía está publicada") Boolean published,
            @NotEmpty(message = "Agrega al menos un paso")
            @Size(max = 40, message = "Una guía puede tener hasta 40 pasos") List<@Valid StepRequest> steps) {
    }

    public record StepRequest(
            @NotNull(message = "Elige la wiki del paso") Long sourceId,
            @NotBlank(message = "Escribe el título de la página del paso")
            @Size(max = 255, message = "El título de la página es demasiado largo") String pageTitle,
            @Size(max = 500, message = "La nota puede tener hasta 500 caracteres") String note) {
    }

    public record ChecklistRequest(
            @NotNull(message = "Elige el juego") Long gameId,
            @NotBlank(message = "El título es obligatorio")
            @Size(max = 120, message = "El título puede tener hasta 120 caracteres") String title,
            @Size(max = 500, message = "La descripción puede tener hasta 500 caracteres") String description,
            @NotNull(message = "Indica si la checklist está publicada") Boolean published,
            @NotEmpty(message = "Agrega al menos un elemento")
            @Size(max = 200, message = "Una checklist puede tener hasta 200 elementos") List<@Valid ItemRequest> items) {
    }

    /** {@code id} viene vacío en los elementos nuevos; así se conserva el progreso de los existentes. */
    public record ItemRequest(
            Long id,
            @NotBlank(message = "Escribe el nombre del elemento")
            @Size(max = 160, message = "El nombre puede tener hasta 160 caracteres") String label,
            Long sourceId,
            @Size(max = 255, message = "El título de la página es demasiado largo") String pageTitle) {
    }

    public record FeaturedRequest(
            @NotNull(message = "Elige el juego") Long gameId,
            @NotNull(message = "Elige la wiki") Long sourceId,
            @NotBlank(message = "Escribe el título de la página")
            @Size(max = 255, message = "El título de la página es demasiado largo") String pageTitle,
            @Size(max = 300, message = "La nota puede tener hasta 300 caracteres") String note) {
    }

    public record ProgressRequest(@NotNull(message = "Indica si el elemento está completado") Boolean done) {
    }

    // ---- Respuestas ----

    public record CuratorGame(Long id, String name, List<SourceSummary> sources) {

        public static CuratorGame from(Game game) {
            return new CuratorGame(game.getId(), game.getName(),
                    game.getSources().stream().filter(s -> s.isActive()).map(SourceSummary::from).toList());
        }
    }

    public record GuideSummary(Long id, Long gameId, String gameName, String title, String summary,
                               boolean published, int stepCount, String author, Instant updatedAt) {

        public static GuideSummary from(Guide guide) {
            return new GuideSummary(guide.getId(), guide.getGame().getId(), guide.getGame().getName(),
                    guide.getTitle(), guide.getSummary(), guide.isPublished(), guide.getSteps().size(),
                    guide.getAuthor().getUsername(), guide.getUpdatedAt());
        }
    }

    public record GuideDetail(Long id, Long gameId, String gameName, String title, String summary,
                              boolean published, String author, Instant updatedAt, List<StepView> steps) {

        public static GuideDetail from(Guide guide) {
            return new GuideDetail(guide.getId(), guide.getGame().getId(), guide.getGame().getName(),
                    guide.getTitle(), guide.getSummary(), guide.isPublished(), guide.getAuthor().getUsername(),
                    guide.getUpdatedAt(),
                    guide.getSteps().stream().map(step -> new StepView(step.getPosition(), step.getSource().getId(),
                            step.getSource().getSiteName(), step.getPageTitle(), step.getNote())).toList());
        }
    }

    public record StepView(int position, Long sourceId, String siteName, String pageTitle, String note) {
    }

    public record ChecklistSummary(Long id, Long gameId, String gameName, String title, String description,
                                   boolean published, int itemCount, int doneCount, String author,
                                   Instant updatedAt) {

        public static ChecklistSummary from(Checklist checklist, int doneCount) {
            return new ChecklistSummary(checklist.getId(), checklist.getGame().getId(),
                    checklist.getGame().getName(), checklist.getTitle(), checklist.getDescription(),
                    checklist.isPublished(), checklist.getItems().size(), doneCount,
                    checklist.getAuthor().getUsername(), checklist.getUpdatedAt());
        }
    }

    public record ChecklistDetail(Long id, Long gameId, String gameName, String title, String description,
                                  boolean published, String author, List<ItemView> items) {

        public static ChecklistDetail from(Checklist checklist, Set<Long> doneIds) {
            return new ChecklistDetail(checklist.getId(), checklist.getGame().getId(),
                    checklist.getGame().getName(), checklist.getTitle(), checklist.getDescription(),
                    checklist.isPublished(), checklist.getAuthor().getUsername(),
                    checklist.getItems().stream().map(item -> new ItemView(item.getId(), item.getLabel(),
                            item.getSource() == null ? null : item.getSource().getId(),
                            item.getSource() == null ? null : item.getSource().getSiteName(),
                            item.getPageTitle(), doneIds.contains(item.getId()))).toList());
        }
    }

    public record ItemView(Long id, String label, Long sourceId, String siteName, String pageTitle, boolean done) {
    }

    public record FeaturedView(Long id, Long gameId, String gameName, Long sourceId, String siteName,
                               String pageTitle, String note, String curator) {

        public static FeaturedView from(FeaturedPage page) {
            return new FeaturedView(page.getId(), page.getGame().getId(), page.getGame().getName(),
                    page.getSource().getId(), page.getSource().getSiteName(), page.getPageTitle(), page.getNote(),
                    page.getCurator().getUsername());
        }
    }
}
