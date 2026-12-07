package mx.edu.utez.wikiverse.service;

import mx.edu.utez.wikiverse.dto.ModerationDtos.BanRequest;
import mx.edu.utez.wikiverse.dto.ModerationDtos.BanResult;
import mx.edu.utez.wikiverse.dto.ModerationDtos.BanView;
import mx.edu.utez.wikiverse.exception.ApiException;
import mx.edu.utez.wikiverse.model.ForumBan;
import mx.edu.utez.wikiverse.model.User;
import mx.edu.utez.wikiverse.repository.ForumBanRepository;
import mx.edu.utez.wikiverse.repository.UserRepository;
import mx.edu.utez.wikiverse.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Suspensiones del foro. Una persona suspendida puede leer, pero no abrir temas, responder ni dar
 * «me gusta» hasta que termine la suspensión o la levanten. Al suspender se puede quitar también
 * todo lo que escribió.
 */
@Service
public class ModerationService {

    private final ForumBanRepository bans;
    private final UserRepository users;
    private final ForumService forum;
    private final CurrentUser currentUser;

    public ModerationService(ForumBanRepository bans, UserRepository users, ForumService forum,
                             CurrentUser currentUser) {
        this.bans = bans;
        this.users = users;
        this.forum = forum;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public List<BanView> activeBans() {
        return bans.findActive(Instant.now()).stream().map(BanView::from).toList();
    }

    @Transactional
    public BanResult ban(BanRequest request, Jwt jwt) {
        User moderator = currentUser.require(jwt);
        User target = users.findByUsernameIgnoreCase(request.username().strip())
                .orElseThrow(() -> ApiException.notFound("No existe un usuario con ese nombre"));
        if (!ForumService.canBan(jwt, target)) {
            throw new ApiException(HttpStatus.FORBIDDEN, target.getId().equals(moderator.getId())
                    ? "No puedes suspenderte a ti mismo"
                    : "No puedes suspender a un " + target.getRole().name().toLowerCase());
        }
        Instant expiresAt = request.hours() == null ? null : Instant.now().plus(Duration.ofHours(request.hours()));
        String reason = request.reason().strip();
        ForumBan ban = bans.findByUserId(target.getId())
                .map(found -> {
                    found.renew(moderator, reason, expiresAt);
                    return found;
                })
                .orElseGet(() -> bans.save(new ForumBan(target, moderator, reason, expiresAt)));
        int[] removed = request.removeContent() ? forum.removeContentOf(target.getId()) : new int[] {0, 0};
        return new BanResult(BanView.from(ban), removed[0], removed[1]);
    }

    @Transactional
    public void lift(Long userId, Jwt jwt) {
        currentUser.require(jwt);
        ForumBan ban = bans.findByUserId(userId)
                .orElseThrow(() -> ApiException.notFound("Esa persona no está suspendida"));
        if (!ForumService.canBan(jwt, ban.getUser())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "No puedes levantar esta suspensión");
        }
        bans.delete(ban);
    }
}
