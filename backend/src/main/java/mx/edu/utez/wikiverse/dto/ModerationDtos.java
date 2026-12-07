package mx.edu.utez.wikiverse.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import mx.edu.utez.wikiverse.model.ForumBan;
import mx.edu.utez.wikiverse.model.Role;

import java.time.Instant;

public final class ModerationDtos {

    private ModerationDtos() {
    }

    /** Suspende a {@code username}; sin {@code hours} la suspensión es permanente. */
    public record BanRequest(
            @NotBlank(message = "Indica a quién vas a suspender") String username,
            @Positive(message = "La duración debe ser de al menos una hora")
            @Max(value = 8760, message = "Una suspensión temporal dura como máximo un año") Integer hours,
            @NotBlank(message = "Escribe el motivo")
            @Size(max = 300, message = "El motivo no puede pasar de 300 caracteres") String reason,
            boolean removeContent) {
    }

    public record BanView(Long userId, String username, Role role, String reason, String moderatorName,
                          Instant createdAt, Instant expiresAt) {

        public static BanView from(ForumBan ban) {
            return new BanView(ban.getUser().getId(), ban.getUser().getUsername(), ban.getUser().getRole(),
                    ban.getReason(), ban.getModerator().getUsername(), ban.getCreatedAt(), ban.getExpiresAt());
        }
    }

    /** Resultado de suspender: la suspensión y cuánto contenido se quitó del foro. */
    public record BanResult(BanView ban, int removedThreads, int removedMessages) {
    }

    /** Aviso para quien está suspendido. */
    public record BanNotice(String reason, Instant expiresAt) {

        public static BanNotice from(ForumBan ban) {
            return new BanNotice(ban.getReason(), ban.getExpiresAt());
        }
    }
}
