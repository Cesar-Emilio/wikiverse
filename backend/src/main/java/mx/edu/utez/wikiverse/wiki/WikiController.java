package mx.edu.utez.wikiverse.wiki;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import mx.edu.utez.wikiverse.wiki.WikiDtos.PageResponse;
import mx.edu.utez.wikiverse.wiki.WikiDtos.SearchResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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
            @RequestParam(required = false) Long gameId) {
        return wikiService.search(query.trim(), gameId);
    }

    @GetMapping("/sources/{sourceId}/page")
    public PageResponse page(@PathVariable Long sourceId,
                             @RequestParam @NotBlank(message = "Falta el título de la página")
                             @Size(max = 255, message = "El título es demasiado largo") String title) {
        return wikiService.page(sourceId, title);
    }
}
