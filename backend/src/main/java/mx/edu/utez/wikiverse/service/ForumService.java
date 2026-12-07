package mx.edu.utez.wikiverse.service;

import mx.edu.utez.wikiverse.config.ForumProperties;
import mx.edu.utez.wikiverse.model.ForumBan;
import mx.edu.utez.wikiverse.model.ForumLike;
import mx.edu.utez.wikiverse.model.ForumMessage;
import mx.edu.utez.wikiverse.model.ForumThread;
import mx.edu.utez.wikiverse.repository.ForumBanRepository;
import mx.edu.utez.wikiverse.repository.ForumLikeRepository;
import mx.edu.utez.wikiverse.repository.ForumMessageRepository;
import mx.edu.utez.wikiverse.repository.ForumThreadRepository;

import mx.edu.utez.wikiverse.model.Game;
import mx.edu.utez.wikiverse.repository.GameRepository;
import mx.edu.utez.wikiverse.exception.ApiException;
import mx.edu.utez.wikiverse.security.CurrentUser;
import mx.edu.utez.wikiverse.dto.ModerationDtos.BanNotice;
import mx.edu.utez.wikiverse.dto.ForumDtos.CreatedThread;
import mx.edu.utez.wikiverse.dto.ForumDtos.ForumOverview;
import mx.edu.utez.wikiverse.dto.ForumDtos.LikeState;
import mx.edu.utez.wikiverse.dto.ForumDtos.MessageRequest;
import mx.edu.utez.wikiverse.dto.ForumDtos.MessageView;
import mx.edu.utez.wikiverse.dto.ForumDtos.ThreadDetail;
import mx.edu.utez.wikiverse.dto.ForumDtos.ThreadRequest;
import mx.edu.utez.wikiverse.dto.ForumDtos.ThreadSummary;
import mx.edu.utez.wikiverse.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Foro por juego, al estilo de un café: cualquiera abre un tema y los demás responden.
 * <ul>
 *   <li>Un tema desaparece para siempre si pasa el tiempo de vida (24 h) sin mensajes nuevos.</li>
 *   <li>El foro tiene un cupo de temas vivos. Si está lleno, el tema nuevo entra y sale el menos
 *       popular (menos mensajes y «me gusta»; si empatan, el que lleva más tiempo sin actividad).</li>
 *   <li>Cada persona solo puede tener unos cuantos temas abiertos a la vez.</li>
 *   <li>Los moderadores y el SuperAdmin borran contenido en todo el foro y pueden suspender a una persona;
 *       los curadores solo borran contenido en los temas de sus juegos.</li>
 * </ul>
 */
@Service
public class ForumService {

    private static final Logger log = LoggerFactory.getLogger(ForumService.class);

    private final ForumThreadRepository threads;
    private final ForumMessageRepository messages;
    private final ForumLikeRepository likes;
    private final ForumBanRepository bans;
    private final GameRepository games;
    private final CurrentUser currentUser;
    private final ForumProperties props;
    private final TransactionTemplate tx;
    // Crear temas va en fila para que dos altas simultáneas no rebasen el cupo
    private final ReentrantLock createLock = new ReentrantLock();

    public ForumService(ForumThreadRepository threads, ForumMessageRepository messages, ForumLikeRepository likes,
                        ForumBanRepository bans, GameRepository games, CurrentUser currentUser, ForumProperties props, TransactionTemplate tx) {
        this.threads = threads;
        this.messages = messages;
        this.likes = likes;
        this.bans = bans;
        this.games = games;
        this.currentUser = currentUser;
        this.props = props;
        this.tx = tx;
    }

    private Instant cutoff() {
        return Instant.now().minus(props.lifetime());
    }

    @Transactional(readOnly = true)
    public ForumOverview overview(Long gameId, Jwt jwt) {
        Long userId = CurrentUser.id(jwt);
        Instant cutoff = cutoff();
        List<ThreadSummary> alive = threads.findAlive(cutoff, gameId).stream()
                .map(thread -> summary(thread, userId))
                .toList();
        BanNotice ban = activeBan(userId).map(BanNotice::from).orElse(null);
        return new ForumOverview(props.lifetime().toHours(), props.maxThreads(), props.maxThreadsPerUser(),
                threads.countByAuthorIdAndLastActivityAtAfter(userId, cutoff), ban,
                CurrentUser.isForumModerator(jwt), alive);
    }

    public CreatedThread create(ThreadRequest request, Jwt jwt) {
        createLock.lock();
        try {
            return tx.execute(status -> {
                User author = currentUser.require(jwt);
                requireNotBanned(author);
                Game game = games.findById(request.gameId())
                        .filter(Game::isActive)
                        .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Ese juego no está disponible"));
                Instant cutoff = cutoff();
                if (threads.countByAuthorIdAndLastActivityAtAfter(author.getId(), cutoff) >= props.maxThreadsPerUser()) {
                    throw ApiException.conflict("Ya tienes " + props.maxThreadsPerUser()
                            + " temas abiertos. Espera a que alguno termine para abrir otro.");
                }

                // Si el foro está lleno, salen de la cola los temas menos populares
                List<String> removed = new ArrayList<>();
                long overflow = threads.countByLastActivityAtAfter(cutoff) - props.maxThreads() + 1;
                if (overflow > 0) {
                    List<ForumThread> leaving = threads.findLeastPopular(cutoff, PageRequest.of(0, (int) overflow));
                    leaving.forEach(thread -> removed.add(thread.getTitle()));
                    delete(leaving.stream().map(ForumThread::getId).toList());
                }

                ForumThread thread = threads.save(new ForumThread(game, author, request.title().strip()));
                ForumMessage opening = messages.save(new ForumMessage(thread, author, request.body().strip()));
                thread.messagePosted(opening);
                return new CreatedThread(summary(thread, author.getId()), removed);
            });
        } finally {
            createLock.unlock();
        }
    }

    @Transactional(readOnly = true)
    public ThreadDetail detail(Long threadId, Jwt jwt) {
        Long userId = CurrentUser.id(jwt);
        ForumThread thread = requireAlive(threadId);
        boolean moderator = canModerate(thread, jwt);
        Set<Long> liked = new HashSet<>(likes.findLikedMessageIds(userId, threadId));
        List<ForumMessage> list = messages.findByThread(threadId);
        Long openingId = list.isEmpty() ? null : list.getFirst().getId();
        List<MessageView> views = list.stream()
                .map(message -> view(message, jwt, moderator, liked.contains(message.getId()),
                        message.getId().equals(openingId)))
                .toList();
        return new ThreadDetail(summary(thread, userId), canDeleteThread(thread, userId, moderator), moderator, views);
    }

    @Transactional
    public MessageView reply(Long threadId, MessageRequest request, Jwt jwt) {
        User author = currentUser.require(jwt);
        requireNotBanned(author);
        ForumThread thread = requireAlive(threadId);
        ForumMessage message = messages.save(new ForumMessage(thread, author, request.body().strip()));
        thread.messagePosted(message);
        return view(message, jwt, canModerate(thread, jwt), false, false);
    }

    @Transactional
    public void deleteThread(Long threadId, Jwt jwt) {
        currentUser.require(jwt);
        ForumThread thread = requireAlive(threadId);
        if (!canDeleteThread(thread, CurrentUser.id(jwt), canModerate(thread, jwt))) {
            throw new ApiException(HttpStatus.FORBIDDEN,
                    "Solo puedes borrar tu tema mientras nadie haya respondido");
        }
        delete(List.of(threadId));
    }

    @Transactional
    public void deleteMessage(Long messageId, Jwt jwt) {
        currentUser.require(jwt);
        ForumMessage message = requireAliveMessage(messageId);
        ForumThread thread = message.getThread();
        boolean opening = messages.findFirstByThreadIdOrderByCreatedAtAscIdAsc(thread.getId())
                .map(first -> first.getId().equals(messageId))
                .orElse(false);
        if (opening) {
            throw ApiException.conflict("El primer mensaje abre el tema: para quitarlo, borra el tema");
        }
        boolean mine = message.getAuthor().getId().equals(CurrentUser.id(jwt));
        if (!mine && !canModerate(thread, jwt)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Solo puedes borrar tus propios mensajes");
        }
        likes.deleteByMessageId(messageId);
        thread.messageRemoved(message);
        messages.delete(message);
        messages.flush();
        messages.findFirstByThreadIdOrderByCreatedAtDescIdDesc(thread.getId()).ifPresent(thread::previewFrom);
    }

    @Transactional
    public LikeState like(Long messageId, boolean like, Jwt jwt) {
        User user = currentUser.require(jwt);
        requireNotBanned(user);
        ForumMessage message = requireAliveMessage(messageId);
        if (message.getAuthor().getId().equals(user.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "No puedes darle «me gusta» a tu propio mensaje");
        }
        if (like && !likes.existsByMessageIdAndUserId(messageId, user.getId())) {
            likes.save(new ForumLike(message, user));
            message.liked();
        } else if (!like) {
            likes.findByMessageIdAndUserId(messageId, user.getId()).ifPresent(found -> {
                likes.delete(found);
                message.unliked();
            });
        }
        return new LikeState(messageId, message.getLikeCount(), like);
    }

    /** Borra para siempre los temas que pasaron su tiempo de vida sin mensajes. */
    @Scheduled(fixedDelayString = "PT5M", initialDelayString = "PT1M")
    public void purgeExpired() {
        Integer purged = tx.execute(status -> {
            List<Long> expired = threads.findExpiredIds(cutoff());
            if (!expired.isEmpty()) {
                delete(expired);
            }
            bans.deleteExpired(Instant.now());
            return expired.size();
        });
        if (purged != null && purged > 0) {
            log.info("Foro: se eliminaron {} temas sin actividad", purged);
        }
    }

    private void delete(Collection<Long> threadIds) {
        if (threadIds.isEmpty()) {
            return;
        }
        likes.deleteByThreadIds(threadIds);
        messages.deleteByThreadIds(threadIds);
        threads.deleteByIds(threadIds);
    }

    private ForumThread requireAlive(Long threadId) {
        return threads.findAlive(threadId, cutoff()).orElseThrow(() -> ApiException.notFound(
                "Este tema ya no existe: lo borraron o pasó " + props.lifetime().toHours() + " horas sin mensajes"));
    }

    private ForumMessage requireAliveMessage(Long messageId) {
        return messages.findWithThread(messageId)
                .filter(message -> message.getThread().getLastActivityAt().isAfter(cutoff()))
                .orElseThrow(() -> ApiException.notFound("Ese mensaje ya no existe"));
    }

    /** Borran contenido los moderadores, el SuperAdmin y los curadores del juego del tema. */
    private static boolean canModerate(ForumThread thread, Jwt jwt) {
        return CurrentUser.isForumModerator(jwt) || thread.getGame().isCuratedBy(CurrentUser.id(jwt));
    }

    /**
     * Suspenden los moderadores y el SuperAdmin. Nadie se suspende a sí mismo ni al SuperAdmin, y a un
     * moderador solo lo suspende el SuperAdmin.
     */
    public static boolean canBan(Jwt jwt, User target) {
        if (!CurrentUser.isForumModerator(jwt) || target.getId().equals(CurrentUser.id(jwt))) {
            return false;
        }
        return switch (target.getRole()) {
            case SUPERADMIN -> false;
            case MODERADOR -> CurrentUser.isSuperAdmin(jwt);
            default -> true;
        };
    }

    private Optional<ForumBan> activeBan(Long userId) {
        Instant now = Instant.now();
        return bans.findByUserId(userId).filter(ban -> ban.isActive(now));
    }

    private static final DateTimeFormatter BAN_END = DateTimeFormatter
            .ofPattern("d 'de' MMMM 'a las' HH:mm", Locale.forLanguageTag("es-MX"))
            .withZone(ZoneId.of("America/Mexico_City"));

    private void requireNotBanned(User user) {
        activeBan(user.getId()).ifPresent(ban -> {
            String until = ban.getExpiresAt() == null
                    ? "de forma permanente"
                    : "hasta el " + BAN_END.format(ban.getExpiresAt());
            throw new ApiException(HttpStatus.FORBIDDEN,
                    "Estás suspendido del foro " + until + ". Motivo: " + ban.getReason());
        });
    }

    /**
     * Quita del foro todo lo que escribió una persona: sus temas (con las respuestas de otros) y sus
     * mensajes en temas ajenos. Devuelve cuántos temas y mensajes se quitaron.
     */
    @Transactional
    public int[] removeContentOf(Long userId) {
        List<Long> own = threads.findIdsByAuthor(userId);
        delete(own);
        List<ForumMessage> replies = messages.findByAuthor(userId);
        Set<ForumThread> touched = new HashSet<>();
        for (ForumMessage message : replies) {
            likes.deleteByMessageId(message.getId());
            message.getThread().messageRemoved(message);
            touched.add(message.getThread());
            messages.delete(message);
        }
        messages.flush();
        for (ForumThread thread : touched) {
            messages.findFirstByThreadIdOrderByCreatedAtDescIdDesc(thread.getId()).ifPresent(thread::previewFrom);
        }
        return new int[] {own.size(), replies.size()};
    }

    private static boolean canDeleteThread(ForumThread thread, Long userId, boolean moderator) {
        return moderator || (thread.getAuthor().getId().equals(userId) && thread.getMessageCount() <= 1);
    }

    private ThreadSummary summary(ForumThread thread, Long userId) {
        Game game = thread.getGame();
        return new ThreadSummary(thread.getId(), thread.getTitle(), game.getId(), game.getName(), game.getCoverUrl(),
                thread.getAuthor().getUsername(), thread.getAuthor().getRole(), thread.getCreatedAt(),
                thread.getLastActivityAt(), thread.getLastActivityAt().plus(props.lifetime()),
                thread.getMessageCount(), thread.getLikeCount(), thread.getPopularity(),
                thread.getLastAuthor(), thread.getLastPreview(), thread.getAuthor().getId().equals(userId));
    }

    private static MessageView view(ForumMessage message, Jwt jwt, boolean moderator, boolean liked, boolean opening) {
        boolean mine = message.getAuthor().getId().equals(CurrentUser.id(jwt));
        return new MessageView(message.getId(), message.getAuthor().getUsername(), message.getAuthor().getRole(),
                message.getBody(), message.getCreatedAt(), message.getLikeCount(), liked, mine, opening,
                !opening && (mine || moderator), canBan(jwt, message.getAuthor()));
    }
}
