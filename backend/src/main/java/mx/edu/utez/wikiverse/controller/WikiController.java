package mx.edu.utez.wikiverse.controller;

import mx.edu.utez.wikiverse.service.WikiService;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import mx.edu.utez.wikiverse.dto.WikiDtos.PageResponse;
import mx.edu.utez.wikiverse.dto.WikiDtos.SearchResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/wiki")
public class WikiController {

    private final WikiService wikiService;

    public WikiController(WikiService wikiService) {
        this.wikiService = wikiService;
    }

    @GetMapping("/search")
    public SearchResponse search(
            @RequestParam("q") @NotBlank(message = "Escribe qué quieres buscar")
            @Size(min = 2, max = 100, message = "La búsqueda debe tener entre 2 y 100 caracteres") String query,
            @RequestParam(name = "gameId", required = false) List<Long> gameIds,
            @RequestParam(defaultValue = "all") String match,
            @RequestParam(defaultValue = "" + WikiService.DEFAULT_RESULTS_PER_WIKI) int limit) {
        return wikiService.search(query.trim(), gameIds, "title".equalsIgnoreCase(match), limit);
    }

    @GetMapping("/sources/{sourceId}/page")
    public PageResponse page(@PathVariable Long sourceId,
                             @RequestParam @NotBlank(message = "Falta el título de la página")
                             @Size(max = 255, message = "El título es demasiado largo") String title) {
        return wikiService.page(sourceId, title);
    }
}
