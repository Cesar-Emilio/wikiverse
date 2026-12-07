package mx.edu.utez.wikiverse.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import mx.edu.utez.wikiverse.dto.ModerationDtos.BanNotice;
import mx.edu.utez.wikiverse.model.Role;

import java.time.Instant;
import java.util.List;

public final class ForumDtos {

    private ForumDtos() {
    }

    public record ThreadRequest(
            @NotNull(message = "Elige el juego del tema") Long gameId,
            @NotBlank(message = "Escribe el título del tema")
            @Size(min = 3, max = 80, message = "El título debe tener entre 3 y 80 caracteres") String title,
            @NotBlank(message = "Escribe el primer mensaje")
            @Size(max = 1000, message = "El mensaje no puede pasar de 1000 caracteres") String body) {
    }

    public record MessageRequest(
            @NotBlank(message = "Escribe un mensaje")
            @Size(max = 1000, message = "El mensaje no puede pasar de 1000 caracteres") String body) {
    }

    /**
     * Reglas del foro y temas vivos; {@code myThreads} dice cuántos temas tiene abiertos el usuario y
     * {@code ban}, si está suspendido. {@code moderator} indica si modera todo el foro.
     */
    public record ForumOverview(long lifetimeHours, int maxThreads, int maxThreadsPerUser, long myThreads,
                                BanNotice ban, boolean moderator,
                                List<ThreadSummary> threads) {
    }

    public record ThreadSummary(Long id, String title, Long gameId, String gameName, String gameCoverUrl,
                                String authorName, Role authorRole, Instant createdAt, Instant lastActivityAt,
                                Instant expiresAt, int messageCount, int likeCount, int popularity,
                                String lastAuthor, String lastPreview, boolean mine) {
    }

    /** Tema recién creado y, si el foro estaba lleno, el título del tema que salió de la cola. */
    public record CreatedThread(ThreadSummary thread, List<String> removed) {
    }

    public record ThreadDetail(ThreadSummary thread, boolean canDelete, boolean canModerate,
                               List<MessageView> messages) {
    }

    public record MessageView(Long id, String authorName, Role authorRole, String body, Instant createdAt,
                              int likeCount, boolean liked, boolean mine, boolean opening, boolean canDelete,
                              boolean canBan) {
    }

    public record LikeState(Long messageId, int likeCount, boolean liked) {
    }
}
