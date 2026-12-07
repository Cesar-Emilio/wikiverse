package mx.edu.utez.wikiverse.controller;

import mx.edu.utez.wikiverse.model.ReadingHistory;
import mx.edu.utez.wikiverse.repository.ReadingHistoryRepository;

import jakarta.validation.Valid;
import mx.edu.utez.wikiverse.dto.ActivityDtos.HistoryItem;
import mx.edu.utez.wikiverse.dto.ActivityDtos.VisitRequest;
import mx.edu.utez.wikiverse.repository.WikiSourceRepository;
import mx.edu.utez.wikiverse.exception.ApiException;
import mx.edu.utez.wikiverse.security.CurrentUser;
import mx.edu.utez.wikiverse.model.User;
import mx.edu.utez.wikiverse.dto.WikiDtos.PageResponse;
import mx.edu.utez.wikiverse.service.WikiService;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Historial de las páginas que el usuario abrió en el lector. */
@RestController
@RequestMapping("/api/me/history")
public class HistoryController {

    /** Solo se conservan las visitas más recientes de cada usuario. */
    static final int MAX_ENTRIES = 30;

    private final ReadingHistoryRepository history;
    private final WikiSourceRepository sources;
    private final WikiService wikiService;
    private final CurrentUser currentUser;
    private final TransactionTemplate tx;

    public HistoryController(ReadingHistoryRepository history, WikiSourceRepository sources, WikiService wikiService,
                             CurrentUser currentUser, TransactionTemplate tx) {
        this.history = history;
        this.sources = sources;
        this.wikiService = wikiService;
        this.currentUser = currentUser;
        this.tx = tx;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<HistoryItem> recent(@RequestParam(defaultValue = "12") int limit, @AuthenticationPrincipal Jwt jwt) {
        int size = Math.clamp(limit, 1, MAX_ENTRIES);
        return history.findRecent(CurrentUser.id(jwt), PageRequest.of(0, size)).stream()
                .map(HistoryItem::from)
                .toList();
    }

    /**
     * Registra una visita. El título, el nombre visible y la imagen se toman de la página
     * (normalmente ya está en caché porque el lector la acaba de pedir), no de lo que envía el cliente.
     */
    @PostMapping
    public HistoryItem visit(@Valid @RequestBody VisitRequest request, @AuthenticationPrincipal Jwt jwt) {
        PageResponse page = wikiService.page(request.sourceId(), request.title());
        return tx.execute(status -> {
            User user = currentUser.require(jwt);
            ReadingHistory entry = history.findByUserIdAndSourceIdAndTitle(user.getId(), page.sourceId(), page.title())
                    .orElseGet(() -> new ReadingHistory(user, sources.getReferenceById(page.sourceId()), page.title()));
            entry.visit(page.displayTitle(), page.imageUrl());
            history.save(entry);
            List<Long> ids = history.findIdsNewestFirst(user.getId());
            if (ids.size() > MAX_ENTRIES) {
                history.deleteByIds(ids.subList(MAX_ENTRIES, ids.size()));
            }
            return HistoryItem.from(entry);
        });
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void remove(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        ReadingHistory entry = history.findById(id)
                .filter(found -> found.getUser().getId().equals(CurrentUser.id(jwt)))
                .orElseThrow(() -> ApiException.notFound("Esa página no está en tu historial"));
        history.delete(entry);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void clear(@AuthenticationPrincipal Jwt jwt) {
        history.deleteByUserId(CurrentUser.id(jwt));
    }
}
