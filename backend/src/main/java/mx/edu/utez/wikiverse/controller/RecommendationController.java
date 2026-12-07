package mx.edu.utez.wikiverse.controller;

import mx.edu.utez.wikiverse.model.ReadingHistory;
import mx.edu.utez.wikiverse.repository.ReadingHistoryRepository;

import mx.edu.utez.wikiverse.dto.ActivityDtos.ContentRecommendation;
import mx.edu.utez.wikiverse.dto.ActivityDtos.GameRecommendation;
import mx.edu.utez.wikiverse.dto.ActivityDtos.PageRecommendation;
import mx.edu.utez.wikiverse.dto.ActivityDtos.Recommendations;
import mx.edu.utez.wikiverse.model.Game;
import mx.edu.utez.wikiverse.repository.GameRepository;
import mx.edu.utez.wikiverse.model.Genre;
import mx.edu.utez.wikiverse.model.WikiSource;
import mx.edu.utez.wikiverse.security.CurrentUser;
import mx.edu.utez.wikiverse.model.Checklist;
import mx.edu.utez.wikiverse.model.ChecklistItem;
import mx.edu.utez.wikiverse.repository.ChecklistProgressRepository;
import mx.edu.utez.wikiverse.repository.ChecklistRepository;
import mx.edu.utez.wikiverse.model.FeaturedPage;
import mx.edu.utez.wikiverse.repository.FeaturedPageRepository;
import mx.edu.utez.wikiverse.model.Guide;
import mx.edu.utez.wikiverse.repository.GuideRepository;
import mx.edu.utez.wikiverse.repository.GameFollowRepository;
import mx.edu.utez.wikiverse.repository.SavedPageRepository;
import mx.edu.utez.wikiverse.service.WikiService;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Recomendaciones del inicio a partir de los juegos que el usuario sigue (o, si no sigue
 * ninguno, de los que ha leído): páginas destacadas por los curadores que aún no ha visto,
 * guías y checklists de esos juegos, y juegos parecidos por género.
 */
@RestController
@RequestMapping("/api/me/recommendations")
@Transactional(readOnly = true)
public class RecommendationController {

    private static final int MAX_PAGES = 6;
    private static final int MAX_GUIDES = 3;
    private static final int MAX_CHECKLISTS = 3;
    private static final int MAX_GAMES = 4;

    private final GameRepository games;
    private final GameFollowRepository follows;
    private final ReadingHistoryRepository history;
    private final SavedPageRepository saved;
    private final FeaturedPageRepository featured;
    private final GuideRepository guides;
    private final ChecklistRepository checklists;
    private final ChecklistProgressRepository progress;
    private final WikiService wikiService;

    public RecommendationController(GameRepository games, GameFollowRepository follows,
                                    ReadingHistoryRepository history, SavedPageRepository saved,
                                    FeaturedPageRepository featured, GuideRepository guides,
                                    ChecklistRepository checklists, ChecklistProgressRepository progress,
                                    WikiService wikiService) {
        this.games = games;
        this.follows = follows;
        this.history = history;
        this.saved = saved;
        this.featured = featured;
        this.guides = guides;
        this.checklists = checklists;
        this.progress = progress;
        this.wikiService = wikiService;
    }

    @GetMapping
    public Recommendations recommendations(@AuthenticationPrincipal Jwt jwt) {
        Long userId = CurrentUser.id(jwt);
        Map<Long, Game> active = games.findByActiveTrueOrderByNameAsc().stream()
                .collect(Collectors.toMap(Game::getId, Function.identity(), (a, b) -> a, java.util.LinkedHashMap::new));
        Set<Long> followed = follows.findGameIdsByUserId(userId);
        List<ReadingHistory> recent = history.findRecent(userId, PageRequest.of(0, HistoryController.MAX_ENTRIES));

        Set<Long> basis = new LinkedHashSet<>(followed);
        if (basis.isEmpty()) {
            recent.forEach(entry -> basis.add(entry.getSource().getGame().getId()));
        }
        basis.retainAll(active.keySet());
        boolean personalized = !basis.isEmpty();
        Set<Long> scope = personalized ? basis : active.keySet();
        if (scope.isEmpty()) {
            return new Recommendations(false, List.of(), List.of(), List.of());
        }

        // Lo que ya leyó o guardó no se vuelve a recomendar
        Set<String> seen = new HashSet<>();
        recent.forEach(entry -> seen.add(key(entry.getSource().getId(), entry.getTitle())));
        saved.findByUserIdWithSource(userId).forEach(page -> seen.add(key(page.getSource().getId(), page.getTitle())));

        return new Recommendations(personalized,
                pages(scope, seen),
                content(scope, userId),
                similarGames(active, followed, basis, personalized));
    }

    private List<PageRecommendation> pages(Set<Long> scope, Set<String> seen) {
        return featured.findByGameIds(scope).stream()
                .filter(page -> page.getSource().isActive() && page.getGame().isActive())
                .filter(page -> !seen.contains(key(page.getSource().getId(), page.getPageTitle())))
                .limit(MAX_PAGES)
                .map(this::page)
                .toList();
    }

    private PageRecommendation page(FeaturedPage page) {
        WikiSource source = page.getSource();
        Game game = page.getGame();
        return new PageRecommendation(source.getId(), source.getSiteName(), game.getId(), game.getName(),
                game.getCoverUrl(), page.getPageTitle(), page.getNote(),
                wikiService.cachedImage(source.getId(), page.getPageTitle()),
                "Destacada por " + page.getCurator().getUsername());
    }

    private List<ContentRecommendation> content(Set<Long> scope, Long userId) {
        List<ContentRecommendation> result = new ArrayList<>();
        guides.findByGameIds(scope).stream()
                .filter(Guide::isPublished)
                .sorted(Comparator.comparing(Guide::getUpdatedAt).reversed())
                .limit(MAX_GUIDES)
                .forEach(guide -> result.add(new ContentRecommendation("GUIA", guide.getId(), guide.getTitle(),
                        guide.getSummary(), guide.getGame().getId(), guide.getGame().getName(),
                        guide.getGame().getCoverUrl(), plural(guide.getSteps().size(), "paso", "pasos"))));

        List<Checklist> published = checklists.findByGameIds(scope).stream().filter(Checklist::isPublished).toList();
        List<Long> itemIds = published.stream()
                .flatMap(checklist -> checklist.getItems().stream().map(ChecklistItem::getId))
                .toList();
        Set<Long> done = itemIds.isEmpty() ? Set.of() : progress.findDoneItemIds(userId, itemIds);
        published.stream()
                .map(checklist -> Map.entry(checklist,
                        (int) checklist.getItems().stream().filter(item -> done.contains(item.getId())).count()))
                // Las que ya completó no se recomiendan; primero las que tiene empezadas
                .filter(entry -> entry.getValue() < entry.getKey().getItems().size())
                .sorted(Comparator.comparing((Map.Entry<Checklist, Integer> entry) -> entry.getValue()).reversed())
                .limit(MAX_CHECKLISTS)
                .forEach(entry -> {
                    Checklist checklist = entry.getKey();
                    int total = checklist.getItems().size();
                    String detail = entry.getValue() > 0
                            ? entry.getValue() + " de " + total + " completados"
                            : plural(total, "elemento", "elementos");
                    result.add(new ContentRecommendation("CHECKLIST", checklist.getId(), checklist.getTitle(),
                            checklist.getDescription(), checklist.getGame().getId(), checklist.getGame().getName(),
                            checklist.getGame().getCoverUrl(), detail));
                });
        return result;
    }

    /** Juegos que no sigue y que comparten géneros con los suyos; sin datos, los que tienen más wikis. */
    private List<GameRecommendation> similarGames(Map<Long, Game> active, Set<Long> followed, Set<Long> basis,
                                                  boolean personalized) {
        Map<String, Long> genreWeight = basis.stream()
                .map(active::get)
                .flatMap(game -> game.getGenres().stream())
                .collect(Collectors.groupingBy(Genre::getName, Collectors.counting()));

        return active.values().stream()
                .filter(game -> !followed.contains(game.getId()) && !basis.contains(game.getId()))
                .map(game -> Map.entry(game, game.getGenres().stream()
                        .mapToLong(genre -> genreWeight.getOrDefault(genre.getName(), 0L)).sum()))
                .filter(entry -> !personalized || entry.getValue() > 0)
                .sorted(Comparator.comparing((Map.Entry<Game, Long> entry) -> entry.getValue()).reversed()
                        .thenComparing(entry -> -activeSources(entry.getKey())))
                .limit(MAX_GAMES)
                .map(entry -> gameRecommendation(entry.getKey(), genreWeight, personalized))
                .toList();
    }

    private static GameRecommendation gameRecommendation(Game game, Map<String, Long> genreWeight, boolean personalized) {
        List<String> genres = game.getGenres().stream().map(Genre::getName).sorted().toList();
        List<String> shared = genres.stream().filter(genreWeight::containsKey).toList();
        String reason = personalized && !shared.isEmpty()
                ? "Como tus juegos: " + String.join(", ", shared)
                : plural(activeSources(game), "wiki conectada", "wikis conectadas");
        return new GameRecommendation(game.getId(), game.getName(), game.getCoverUrl(), genres, reason);
    }

    private static int activeSources(Game game) {
        return (int) game.getSources().stream().filter(WikiSource::isActive).count();
    }

    private static String plural(int count, String singular, String plural) {
        return count + " " + (count == 1 ? singular : plural);
    }

    private static String key(Long sourceId, String title) {
        return sourceId + "|" + title.trim().replace('_', ' ');
    }
}
