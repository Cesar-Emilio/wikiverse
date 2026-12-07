package mx.edu.utez.wikiverse.controller;

import mx.edu.utez.wikiverse.model.Checklist;
import mx.edu.utez.wikiverse.model.ChecklistItem;
import mx.edu.utez.wikiverse.model.FeaturedPage;
import mx.edu.utez.wikiverse.model.Guide;
import mx.edu.utez.wikiverse.model.GuideStep;
import mx.edu.utez.wikiverse.repository.ChecklistProgressRepository;
import mx.edu.utez.wikiverse.repository.ChecklistRepository;
import mx.edu.utez.wikiverse.repository.FeaturedPageRepository;
import mx.edu.utez.wikiverse.repository.GuideRepository;
import mx.edu.utez.wikiverse.service.CurationAccess;

import jakarta.validation.Valid;
import mx.edu.utez.wikiverse.model.Game;
import mx.edu.utez.wikiverse.model.WikiSource;
import mx.edu.utez.wikiverse.exception.ApiException;
import mx.edu.utez.wikiverse.security.CurrentUser;
import mx.edu.utez.wikiverse.dto.CurationDtos.ChecklistDetail;
import mx.edu.utez.wikiverse.dto.CurationDtos.ChecklistRequest;
import mx.edu.utez.wikiverse.dto.CurationDtos.ChecklistSummary;
import mx.edu.utez.wikiverse.dto.CurationDtos.CuratorGame;
import mx.edu.utez.wikiverse.dto.CurationDtos.FeaturedRequest;
import mx.edu.utez.wikiverse.dto.CurationDtos.FeaturedView;
import mx.edu.utez.wikiverse.dto.CurationDtos.GuideDetail;
import mx.edu.utez.wikiverse.dto.CurationDtos.GuideRequest;
import mx.edu.utez.wikiverse.dto.CurationDtos.GuideSummary;
import mx.edu.utez.wikiverse.dto.CurationDtos.ItemRequest;
import mx.edu.utez.wikiverse.dto.CurationDtos.StepRequest;
import mx.edu.utez.wikiverse.model.User;
import org.springframework.http.HttpStatus;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Panel del curador: guías, checklists y páginas destacadas de sus juegos asignados. */
@RestController
@RequestMapping("/api/curator")
@Transactional
public class CuratorController {

    private final CurationAccess access;
    private final CurrentUser currentUser;
    private final GuideRepository guides;
    private final ChecklistRepository checklists;
    private final ChecklistProgressRepository progress;
    private final FeaturedPageRepository featured;

    public CuratorController(CurationAccess access, CurrentUser currentUser, GuideRepository guides,
                             ChecklistRepository checklists, ChecklistProgressRepository progress,
                             FeaturedPageRepository featured) {
        this.access = access;
        this.currentUser = currentUser;
        this.guides = guides;
        this.checklists = checklists;
        this.progress = progress;
        this.featured = featured;
    }

    @GetMapping("/games")
    public List<CuratorGame> games(@AuthenticationPrincipal Jwt jwt) {
        return access.manageableGames(jwt).stream().map(CuratorGame::from).toList();
    }

    // ---- Guías ----

    @GetMapping("/guides")
    public List<GuideSummary> guides(@AuthenticationPrincipal Jwt jwt) {
        return guides.findByGameIds(gameIds(jwt)).stream().map(GuideSummary::from).toList();
    }

    @GetMapping("/guides/{id}")
    public GuideDetail guide(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return GuideDetail.from(manageableGuide(id, jwt));
    }

    @PostMapping("/guides")
    @ResponseStatus(HttpStatus.CREATED)
    public GuideDetail createGuide(@Valid @RequestBody GuideRequest request, @AuthenticationPrincipal Jwt jwt) {
        Guide guide = new Guide(currentUser.require(jwt));
        applyGuide(guide, request, jwt);
        return GuideDetail.from(guides.save(guide));
    }

    @PutMapping("/guides/{id}")
    public GuideDetail updateGuide(@PathVariable Long id, @Valid @RequestBody GuideRequest request,
                                   @AuthenticationPrincipal Jwt jwt) {
        Guide guide = manageableGuide(id, jwt);
        applyGuide(guide, request, jwt);
        guides.flush();
        return GuideDetail.from(guide);
    }

    @DeleteMapping("/guides/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteGuide(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        guides.delete(manageableGuide(id, jwt));
    }

    private Guide manageableGuide(Long id, Jwt jwt) {
        Guide guide = guides.findById(id).orElseThrow(() -> ApiException.notFound("La guía no existe"));
        access.requireManageable(guide.getGame(), jwt);
        return guide;
    }

    private void applyGuide(Guide guide, GuideRequest request, Jwt jwt) {
        Game game = access.requireManageable(request.gameId(), jwt);
        guide.setGame(game);
        guide.setTitle(request.title().trim());
        guide.setSummary(blankToNull(request.summary()));
        guide.setPublished(request.published());
        guide.getSteps().clear();
        int position = 1;
        for (StepRequest step : request.steps()) {
            WikiSource source = access.requireSourceOf(step.sourceId(), game);
            guide.getSteps().add(new GuideStep(guide, position++, source, step.pageTitle().trim(),
                    blankToNull(step.note())));
        }
    }

    // ---- Checklists ----

    @GetMapping("/checklists")
    public List<ChecklistSummary> checklists(@AuthenticationPrincipal Jwt jwt) {
        return checklists.findByGameIds(gameIds(jwt)).stream().map(c -> ChecklistSummary.from(c, 0)).toList();
    }

    @GetMapping("/checklists/{id}")
    public ChecklistDetail checklist(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return ChecklistDetail.from(manageableChecklist(id, jwt), Set.of());
    }

    @PostMapping("/checklists")
    @ResponseStatus(HttpStatus.CREATED)
    public ChecklistDetail createChecklist(@Valid @RequestBody ChecklistRequest request,
                                           @AuthenticationPrincipal Jwt jwt) {
        Checklist checklist = new Checklist(currentUser.require(jwt));
        applyChecklist(checklist, request, jwt);
        return ChecklistDetail.from(checklists.save(checklist), Set.of());
    }

    @PutMapping("/checklists/{id}")
    public ChecklistDetail updateChecklist(@PathVariable Long id, @Valid @RequestBody ChecklistRequest request,
                                           @AuthenticationPrincipal Jwt jwt) {
        Checklist checklist = manageableChecklist(id, jwt);
        applyChecklist(checklist, request, jwt);
        checklists.flush();
        return ChecklistDetail.from(checklist, Set.of());
    }

    @DeleteMapping("/checklists/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteChecklist(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        Checklist checklist = manageableChecklist(id, jwt);
        List<Long> itemIds = checklist.getItems().stream().map(ChecklistItem::getId).toList();
        if (!itemIds.isEmpty()) {
            progress.deleteByItemIds(itemIds);
        }
        checklists.delete(checklist);
    }

    private Checklist manageableChecklist(Long id, Jwt jwt) {
        Checklist checklist = checklists.findById(id)
                .orElseThrow(() -> ApiException.notFound("La checklist no existe"));
        access.requireManageable(checklist.getGame(), jwt);
        return checklist;
    }

    private void applyChecklist(Checklist checklist, ChecklistRequest request, Jwt jwt) {
        Game game = access.requireManageable(request.gameId(), jwt);
        checklist.setGame(game);
        checklist.setTitle(request.title().trim());
        checklist.setDescription(blankToNull(request.description()));
        checklist.setPublished(request.published());

        // Se conservan los elementos existentes (y el progreso de los jugadores) por su id
        Map<Long, ChecklistItem> existing = new HashMap<>();
        checklist.getItems().forEach(item -> existing.put(item.getId(), item));
        List<ChecklistItem> next = new ArrayList<>();
        int position = 1;
        for (ItemRequest itemRequest : request.items()) {
            ChecklistItem item = itemRequest.id() == null ? null : existing.remove(itemRequest.id());
            if (item == null) {
                item = new ChecklistItem(checklist);
            }
            WikiSource source = null;
            String pageTitle = blankToNull(itemRequest.pageTitle());
            if (itemRequest.sourceId() != null && pageTitle != null) {
                source = access.requireSourceOf(itemRequest.sourceId(), game);
            } else {
                pageTitle = null;
            }
            item.update(position++, itemRequest.label().trim(), source, pageTitle);
            next.add(item);
        }
        if (!existing.isEmpty()) {
            progress.deleteByItemIds(existing.keySet());
        }
        checklist.getItems().clear();
        checklist.getItems().addAll(next);
    }

    // ---- Páginas destacadas ----

    @GetMapping("/featured")
    public List<FeaturedView> featured(@AuthenticationPrincipal Jwt jwt) {
        return featured.findByGameIds(gameIds(jwt)).stream().map(FeaturedView::from).toList();
    }

    @PostMapping("/featured")
    @ResponseStatus(HttpStatus.CREATED)
    public FeaturedView feature(@Valid @RequestBody FeaturedRequest request, @AuthenticationPrincipal Jwt jwt) {
        Game game = access.requireManageable(request.gameId(), jwt);
        WikiSource source = access.requireSourceOf(request.sourceId(), game);
        User curator = currentUser.require(jwt);
        FeaturedPage page = new FeaturedPage(game, source, request.pageTitle().trim(), blankToNull(request.note()), curator);
        return FeaturedView.from(featured.save(page));
    }

    @DeleteMapping("/featured/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unfeature(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        FeaturedPage page = featured.findById(id)
                .orElseThrow(() -> ApiException.notFound("La página destacada no existe"));
        access.requireManageable(page.getGame(), jwt);
        featured.delete(page);
    }

    private List<Long> gameIds(Jwt jwt) {
        List<Long> ids = access.manageableGames(jwt).stream().map(Game::getId).toList();
        // "in ()" vacío no es válido en todas las bases de datos
        return ids.isEmpty() ? List.of(-1L) : ids;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
