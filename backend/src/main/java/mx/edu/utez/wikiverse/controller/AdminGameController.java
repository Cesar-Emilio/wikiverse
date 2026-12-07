package mx.edu.utez.wikiverse.controller;

import mx.edu.utez.wikiverse.model.Game;
import mx.edu.utez.wikiverse.model.WikiSource;
import mx.edu.utez.wikiverse.repository.GameRepository;
import mx.edu.utez.wikiverse.repository.GenreRepository;
import mx.edu.utez.wikiverse.repository.PlatformRepository;

import jakarta.validation.Valid;
import mx.edu.utez.wikiverse.dto.CatalogDtos.AdminGame;
import mx.edu.utez.wikiverse.dto.CatalogDtos.GameRequest;
import mx.edu.utez.wikiverse.controller.NamedCatalogController.NamedItem;
import mx.edu.utez.wikiverse.exception.ApiException;
import mx.edu.utez.wikiverse.model.Role;
import mx.edu.utez.wikiverse.model.User;
import mx.edu.utez.wikiverse.repository.UserRepository;
import mx.edu.utez.wikiverse.client.MediaWikiClient;
import mx.edu.utez.wikiverse.exception.WikiUnavailableException;
import org.springframework.http.HttpStatus;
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

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/admin/games")
public class AdminGameController {

    private static final int MAX_COVER_SUGGESTIONS = 8;

    private final GameRepository games;
    private final GenreRepository genres;
    private final PlatformRepository platforms;
    private final UserRepository users;
    private final MediaWikiClient wikiClient;

    public AdminGameController(GameRepository games, GenreRepository genres, PlatformRepository platforms,
                               UserRepository users, MediaWikiClient wikiClient) {
        this.games = games;
        this.genres = genres;
        this.platforms = platforms;
        this.users = users;
        this.wikiClient = wikiClient;
    }

    /**
     * Imágenes que se pueden usar como portada: la imagen principal de las páginas que coinciden
     * con el nombre del juego en sus wikis activas, empezando por la vigente.
     */
    @GetMapping("/{id}/cover-suggestions")
    @Transactional(readOnly = true)
    public List<String> coverSuggestions(@PathVariable Long id) {
        Game game = games.findById(id).orElseThrow(() -> ApiException.notFound("El juego no existe"));
        Set<String> urls = new LinkedHashSet<>();
        for (WikiSource source : game.getSources()) {
            if (!source.isActive() || urls.size() >= MAX_COVER_SUGGESTIONS) {
                continue;
            }
            try {
                urls.addAll(wikiClient.pageImages(source.getApiUrl(), game.getName(), 4));
            } catch (WikiUnavailableException ex) {
                // Si una wiki no responde se usan las demás
            }
        }
        return urls.stream().limit(MAX_COVER_SUGGESTIONS).toList();
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<AdminGame> list() {
        return games.findAllByOrderByNameAsc().stream().map(AdminGame::from).toList();
    }

    /** Usuarios con rol de curador, para asignarlos a los juegos. */
    @GetMapping("/curators")
    @Transactional(readOnly = true)
    public List<NamedItem> curators() {
        return users.findByRoleAndActiveTrueOrderByUsernameAsc(Role.CURADOR).stream()
                .map(user -> new NamedItem(user.getId(), user.getUsername()))
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public AdminGame create(@Valid @RequestBody GameRequest request) {
        if (games.existsByNameIgnoreCase(request.name().trim())) {
            throw ApiException.conflict("Ya existe un juego con ese nombre");
        }
        Game game = new Game();
        apply(game, request);
        return AdminGame.from(games.save(game));
    }

    @PutMapping("/{id}")
    @Transactional
    public AdminGame update(@PathVariable Long id, @Valid @RequestBody GameRequest request) {
        Game game = games.findById(id).orElseThrow(() -> ApiException.notFound("El juego no existe"));
        if (games.existsByNameIgnoreCaseAndIdNot(request.name().trim(), id)) {
            throw ApiException.conflict("Ya existe un juego con ese nombre");
        }
        apply(game, request);
        return AdminGame.from(game);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        if (!games.existsById(id)) {
            throw ApiException.notFound("El juego no existe");
        }
        games.deleteById(id);
    }

    private void apply(Game game, GameRequest request) {
        game.setName(request.name().trim());
        game.setDescription(blankToNull(request.description()));
        game.setCoverUrl(blankToNull(request.coverUrl()));
        game.setReleaseYear(request.releaseYear());
        game.setActive(request.active());

        replace(game.getGenres(), genres.findAllById(ids(request.genreIds())), request.genreIds(), "género");
        replace(game.getPlatforms(), platforms.findAllById(ids(request.platformIds())), request.platformIds(), "plataforma");

        List<User> curators = users.findAllById(ids(request.curatorIds()));
        if (curators.stream().anyMatch(user -> user.getRole() != Role.CURADOR)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Solo se pueden asignar usuarios con rol de curador");
        }
        replace(game.getCurators(), curators, request.curatorIds(), "curador");
    }

    private static <T> void replace(Set<T> target, List<T> found, Set<Long> requested, String label) {
        if (found.size() != ids(requested).size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Algún " + label + " seleccionado ya no existe");
        }
        target.clear();
        target.addAll(found);
    }

    private static Set<Long> ids(Set<Long> ids) {
        return ids == null ? Set.of() : new HashSet<>(ids);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
