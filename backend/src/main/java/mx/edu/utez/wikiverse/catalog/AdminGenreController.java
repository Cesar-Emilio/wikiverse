package mx.edu.utez.wikiverse.catalog;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/genres")
public class AdminGenreController extends NamedCatalogController<Genre> {

    private final GameRepository games;

    public AdminGenreController(GenreRepository genres, GameRepository games) {
        super(genres, Genre::new, "un género");
        this.games = games;
    }

    @Override
    protected boolean isInUse(Long id) {
        return games.existsByGenresId(id);
    }
}
