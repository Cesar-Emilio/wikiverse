package mx.edu.utez.wikiverse.controller;

import mx.edu.utez.wikiverse.model.Checklist;
import mx.edu.utez.wikiverse.model.ChecklistItem;
import mx.edu.utez.wikiverse.model.ChecklistProgress;
import mx.edu.utez.wikiverse.model.Guide;
import mx.edu.utez.wikiverse.repository.ChecklistProgressRepository;
import mx.edu.utez.wikiverse.repository.ChecklistRepository;
import mx.edu.utez.wikiverse.repository.GuideRepository;
import mx.edu.utez.wikiverse.service.CurationAccess;

import jakarta.validation.Valid;
import mx.edu.utez.wikiverse.model.Game;
import mx.edu.utez.wikiverse.exception.ApiException;
import mx.edu.utez.wikiverse.security.CurrentUser;
import mx.edu.utez.wikiverse.dto.CurationDtos.ChecklistDetail;
import mx.edu.utez.wikiverse.dto.CurationDtos.GuideDetail;
import mx.edu.utez.wikiverse.dto.CurationDtos.ProgressRequest;
import mx.edu.utez.wikiverse.model.User;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

/** Guías y checklists publicadas, y el progreso de cada jugador en las checklists. */
@RestController
@Transactional
public class CurationReadController {

    private final GuideRepository guides;
    private final ChecklistRepository checklists;
    private final ChecklistProgressRepository progress;
    private final CurationAccess access;
    private final CurrentUser currentUser;

    public CurationReadController(GuideRepository guides, ChecklistRepository checklists,
                                  ChecklistProgressRepository progress, CurationAccess access,
                                  CurrentUser currentUser) {
        this.guides = guides;
        this.checklists = checklists;
        this.progress = progress;
        this.access = access;
        this.currentUser = currentUser;
    }

    @GetMapping("/api/guides/{id}")
    public GuideDetail guide(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        Guide guide = guides.findById(id)
                .filter(found -> isVisible(found.isPublished(), found.getGame().isActive(), found.getGame(), jwt))
                .orElseThrow(() -> ApiException.notFound("La guía no existe"));
        return GuideDetail.from(guide);
    }

    @GetMapping("/api/checklists/{id}")
    public ChecklistDetail checklist(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        Checklist checklist = visibleChecklist(id, jwt);
        List<Long> itemIds = checklist.getItems().stream().map(ChecklistItem::getId).toList();
        return ChecklistDetail.from(checklist, itemIds.isEmpty()
                ? Set.of()
                : progress.findDoneItemIds(CurrentUser.id(jwt), itemIds));
    }

    @PutMapping("/api/checklists/{id}/items/{itemId}/progress")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setProgress(@PathVariable Long id, @PathVariable Long itemId,
                            @Valid @RequestBody ProgressRequest request, @AuthenticationPrincipal Jwt jwt) {
        Checklist checklist = visibleChecklist(id, jwt);
        ChecklistItem item = checklist.getItems().stream()
                .filter(candidate -> candidate.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("El elemento no existe en esta checklist"));
        User user = currentUser.require(jwt);
        var existing = progress.findByUserIdAndItemId(user.getId(), itemId);
        if (request.done() && existing.isEmpty()) {
            progress.save(new ChecklistProgress(user, item));
        } else if (!request.done()) {
            existing.ifPresent(progress::delete);
        }
    }

    private Checklist visibleChecklist(Long id, Jwt jwt) {
        return checklists.findById(id)
                .filter(found -> isVisible(found.isPublished(), found.getGame().isActive(), found.getGame(), jwt))
                .orElseThrow(() -> ApiException.notFound("La checklist no existe"));
    }

    /** Los borradores solo los ven quienes pueden editarlos. */
    private boolean isVisible(boolean published, boolean gameActive, Game game, Jwt jwt) {
        return (published && gameActive) || access.canManage(game, jwt);
    }
}
