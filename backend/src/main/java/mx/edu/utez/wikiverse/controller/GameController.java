package mx.edu.utez.wikiverse.controller;

import mx.edu.utez.wikiverse.model.Checklist;
import mx.edu.utez.wikiverse.model.ChecklistItem;
import mx.edu.utez.wikiverse.repository.ChecklistProgressRepository;
import mx.edu.utez.wikiverse.repository.ChecklistRepository;
import mx.edu.utez.wikiverse.repository.FeaturedPageRepository;
import mx.edu.utez.wikiverse.repository.GuideRepository;
import mx.edu.utez.wikiverse.service.CurationAccess;

import mx.edu.utez.wikiverse.dto.CatalogDtos.GameSummary;
import mx.edu.utez.wikiverse.dto.CatalogDtos.SourceSummary;
import mx.edu.utez.wikiverse.model.Game;
import mx.edu.utez.wikiverse.repository.GameRepository;
import mx.edu.utez.wikiverse.model.WikiSource;
import mx.edu.utez.wikiverse.exception.ApiException;
import mx.edu.utez.wikiverse.security.CurrentUser;
import mx.edu.utez.wikiverse.dto.CurationDtos.ChecklistSummary;
import mx.edu.utez.wikiverse.dto.CurationDtos.FeaturedView;
import mx.edu.utez.wikiverse.dto.CurationDtos.GuideSummary;
import mx.edu.utez.wikiverse.repository.GameFollowRepository;
import mx.edu.utez.wikiverse.model.User;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

/** Catálogo de juegos como lo ven los usuarios, con la ficha completa de cada juego. */
@RestController
@RequestMapping("/api/games")
@Transactional(readOnly = true)
public class GameController {

    private final GameRepository games;
    private final GameFollowRepository follows;
    private final GuideRepository guides;
    private final ChecklistRepository checklists;
    private final ChecklistProgressRepository progress;
    private final FeaturedPageRepository featured;
    private final CurationAccess access;

    public GameController(GameRepository games, GameFollowRepository follows, GuideRepository guides,
                          ChecklistRepository checklists, ChecklistProgressRepository progress,
                          FeaturedPageRepository featured, CurationAccess access) {
        this.games = games;
        this.follows = follows;
        this.guides = guides;
        this.checklists = checklists;
        this.progress = progress;
        this.featured = featured;
        this.access = access;
    }

    @GetMapping
    public List<GameSummary> list(@AuthenticationPrincipal Jwt jwt) {
        Set<Long> followed = follows.findGameIdsByUserId(CurrentUser.id(jwt));
        return games.findByActiveTrueOrderByNameAsc().stream()
                .map(game -> GameSummary.from(game, followed.contains(game.getId())))
                .toList();
    }

    @GetMapping("/{id}")
    public GameDetail detail(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        Game game = games.findById(id).filter(Game::isActive)
                .orElseThrow(() -> ApiException.notFound("El juego no existe"));
        Long userId = CurrentUser.id(jwt);

        List<Checklist> gameChecklists = checklists.findByGameIdAndPublishedTrueOrderByTitleAsc(id);
        List<Long> itemIds = gameChecklists.stream()
                .flatMap(checklist -> checklist.getItems().stream().map(ChecklistItem::getId))
                .toList();
        Set<Long> done = itemIds.isEmpty() ? Set.of() : progress.findDoneItemIds(userId, itemIds);

        return new GameDetail(
                GameSummary.from(game, follows.findByUserIdAndGameId(userId, id).isPresent()),
                game.getSources().stream().filter(WikiSource::isActive).map(SourceSummary::from).toList(),
                featured.findByGameId(id).stream().filter(page -> page.getSource().isActive())
                        .map(FeaturedView::from).toList(),
                guides.findByGameIdAndPublishedTrueOrderByTitleAsc(id).stream().map(GuideSummary::from).toList(),
                gameChecklists.stream().map(checklist -> ChecklistSummary.from(checklist,
                        (int) checklist.getItems().stream().filter(item -> done.contains(item.getId())).count()))
                        .toList(),
                game.getCurators().stream().filter(User::isActive).map(User::getUsername).sorted().toList(),
                access.canManage(game, jwt));
    }

    public record GameDetail(GameSummary game, List<SourceSummary> sources, List<FeaturedView> featured,
                             List<GuideSummary> guides, List<ChecklistSummary> checklists,
                             List<String> curators, boolean canCurate) {
    }
}
