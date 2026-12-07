package mx.edu.utez.wikiverse.controller;

import mx.edu.utez.wikiverse.model.Platform;
import mx.edu.utez.wikiverse.repository.GameRepository;
import mx.edu.utez.wikiverse.repository.PlatformRepository;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/platforms")
public class AdminPlatformController extends NamedCatalogController<Platform> {

    private final GameRepository games;

    public AdminPlatformController(PlatformRepository platforms, GameRepository games) {
        super(platforms, Platform::new, "una plataforma");
        this.games = games;
    }

    @Override
    protected boolean isInUse(Long id) {
        return games.existsByPlatformsId(id);
    }
}
