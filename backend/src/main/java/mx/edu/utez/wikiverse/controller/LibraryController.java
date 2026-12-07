package mx.edu.utez.wikiverse.controller;

import mx.edu.utez.wikiverse.model.GameFollow;
import mx.edu.utez.wikiverse.model.SavedPage;
import mx.edu.utez.wikiverse.repository.GameFollowRepository;
import mx.edu.utez.wikiverse.repository.SavedPageRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import mx.edu.utez.wikiverse.model.Game;
import mx.edu.utez.wikiverse.repository.GameRepository;
import mx.edu.utez.wikiverse.model.WikiSource;
import mx.edu.utez.wikiverse.repository.WikiSourceRepository;
import mx.edu.utez.wikiverse.exception.ApiException;
import mx.edu.utez.wikiverse.security.CurrentUser;
import mx.edu.utez.wikiverse.model.User;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

/** Biblioteca personal: páginas guardadas y juegos seguidos. */
@RestController
@RequestMapping("/api/me")
public class LibraryController {

    private final SavedPageRepository saved;
    private final GameFollowRepository follows;
    private final WikiSourceRepository sources;
    private final GameRepository games;
    private final CurrentUser currentUser;

    public LibraryController(SavedPageRepository saved, GameFollowRepository follows, WikiSourceRepository sources,
                             GameRepository games, CurrentUser currentUser) {
        this.saved = saved;
        this.follows = follows;
        this.sources = sources;
        this.games = games;
        this.currentUser = currentUser;
    }

    @GetMapping("/saved")
    @Transactional(readOnly = true)
    public List<SavedItem> savedPages(@AuthenticationPrincipal Jwt jwt) {
        return saved.findByUserIdWithSource(CurrentUser.id(jwt)).stream().map(SavedItem::from).toList();
    }

    @PostMapping("/saved")
    @Transactional
    public ResponseEntity<SavedItem> save(@Valid @RequestBody SaveRequest request, @AuthenticationPrincipal Jwt jwt) {
        User user = currentUser.require(jwt);
        String title = request.title().trim();
        var existing = saved.findByUserIdAndSourceIdAndTitle(user.getId(), request.sourceId(), title);
        if (existing.isPresent()) {
            return ResponseEntity.ok(SavedItem.from(existing.get()));
        }
        WikiSource source = sources.findById(request.sourceId())
                .filter(WikiSource::isActive)
                .orElseThrow(() -> ApiException.notFound("La wiki no existe"));
        SavedPage page = saved.save(new SavedPage(user, source, title));
        return ResponseEntity.status(HttpStatus.CREATED).body(SavedItem.from(page));
    }

    @DeleteMapping("/saved/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void unsave(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        SavedPage page = saved.findById(id)
                .filter(found -> found.getUser().getId().equals(CurrentUser.id(jwt)))
                .orElseThrow(() -> ApiException.notFound("Esa página no está en tus guardadas"));
        saved.delete(page);
    }

    @GetMapping("/games")
    @Transactional(readOnly = true)
    public List<FollowedGame> followedGames(@AuthenticationPrincipal Jwt jwt) {
        return follows.findActiveByUserId(CurrentUser.id(jwt)).stream()
                .map(follow -> FollowedGame.from(follow.getGame()))
                .toList();
    }

    @PutMapping("/games/{gameId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void follow(@PathVariable Long gameId, @AuthenticationPrincipal Jwt jwt) {
        User user = currentUser.require(jwt);
        if (follows.findByUserIdAndGameId(user.getId(), gameId).isPresent()) {
            return;
        }
        Game game = games.findById(gameId).filter(Game::isActive)
                .orElseThrow(() -> ApiException.notFound("El juego no existe"));
        follows.save(new GameFollow(user, game));
    }

    @DeleteMapping("/games/{gameId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void unfollow(@PathVariable Long gameId, @AuthenticationPrincipal Jwt jwt) {
        follows.findByUserIdAndGameId(CurrentUser.id(jwt), gameId).ifPresent(follows::delete);
    }

    public record SaveRequest(
            @NotNull(message = "Falta la wiki") Long sourceId,
            @NotBlank(message = "Falta el título") @Size(max = 255, message = "El título es demasiado largo") String title) {
    }

    public record SavedItem(Long id, Long sourceId, String siteName, String host, Long gameId, String gameName,
                            String title, Instant savedAt) {

        static SavedItem from(SavedPage page) {
            WikiSource source = page.getSource();
            return new SavedItem(page.getId(), source.getId(), source.getSiteName(), source.getHost(),
                    source.getGame().getId(), source.getGame().getName(), page.getTitle(), page.getSavedAt());
        }
    }

    public record FollowedGame(Long id, String name, String coverUrl) {

        static FollowedGame from(Game game) {
            return new FollowedGame(game.getId(), game.getName(), game.getCoverUrl());
        }
    }
}
