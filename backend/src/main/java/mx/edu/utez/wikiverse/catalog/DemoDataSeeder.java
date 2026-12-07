package mx.edu.utez.wikiverse.catalog;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Carga catálogos de ejemplo con wikis reales para demostrar la app. Solo se ejecuta si
 * DEMO_DATA=true y todavía no hay juegos registrados. Los datos de cada wiki (nombre, dominio,
 * formato de enlaces e idioma) son los que reporta su propia API.
 */
@Component
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    /** Portadas tomadas de las wikis de cada juego y de su página en Steam. */
    private static final Map<String, String> COVERS = Map.of(
            "Minecraft", "https://static.wikia.nocookie.net/minecraft_es_gamepedia/images/c/cc/Minecraft_Java_%26_Bedrock_2024_key_art.jpg/revision/latest/scale-to-width-down/640?cb=20250228231939",
            "Terraria", "https://cdn.cloudflare.steamstatic.com/steam/apps/105600/header.jpg",
            "Pokémon", "https://images.wikidexcdn.net/mwuploads/wikidex/4/4d/latest/20260209133323/Logo_de_Pok%C3%A9mon.svg",
            "The Legend of Zelda", "https://static.wikia.nocookie.net/zelda_gamepedia_en/images/6/60/TLoZ_English_Logo.png/revision/latest/scale-to-width-down/640?cb=20170127011154",
            "The Binding of Isaac", "https://cdn.cloudflare.steamstatic.com/steam/apps/250900/header.jpg");

    private final boolean enabled;
    private final GameRepository games;
    private final PlatformRepository platforms;
    private final GenreRepository genres;
    private final WikiSourceRepository wikis;

    public DemoDataSeeder(@Value("${app.demo-data:false}") boolean enabled, GameRepository games,
                          PlatformRepository platforms, GenreRepository genres, WikiSourceRepository wikis) {
        this.enabled = enabled;
        this.games = games;
        this.platforms = platforms;
        this.genres = genres;
        this.wikis = wikis;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!enabled || games.count() > 0) {
            return;
        }
        Map<String, Platform> platformByName = new HashMap<>();
        for (String name : List.of("PC", "PlayStation", "Xbox", "Nintendo Switch", "Móvil")) {
            Platform platform = new Platform();
            platform.setName(name);
            platformByName.put(name, platforms.save(platform));
        }
        Map<String, Genre> genreByName = new HashMap<>();
        for (String name : List.of("Sandbox", "Supervivencia", "Aventura", "RPG", "Roguelike", "Acción")) {
            Genre genre = new Genre();
            genre.setName(name);
            genreByName.put(name, genres.save(genre));
        }

        Game minecraft = game("Minecraft", 2011,
                "Mundo de bloques para explorar, construir y sobrevivir.",
                List.of("Sandbox", "Supervivencia"), List.of("PC", "PlayStation", "Xbox", "Nintendo Switch", "Móvil"),
                platformByName, genreByName);
        wiki(minecraft, "https://es.minecraft.wiki/api.php", "Minecraft Wiki", "https://es.minecraft.wiki", "/w/$1", "es", WikiStatus.VIGENTE);
        wiki(minecraft, "https://minecraft.fandom.com/es/api.php", "Minecraft Wiki (Fandom)", "https://minecraft.fandom.com", "/es/wiki/$1", "es", WikiStatus.SIN_MANTENIMIENTO);

        Game terraria = game("Terraria", 2011,
                "Aventura en 2D de exploración, construcción y combate contra jefes.",
                List.of("Sandbox", "Aventura", "Acción"), List.of("PC", "PlayStation", "Xbox", "Nintendo Switch", "Móvil"),
                platformByName, genreByName);
        wiki(terraria, "https://terraria.wiki.gg/es/api.php", "Terraria Wiki", "https://terraria.wiki.gg", "/es/wiki/$1", "es", WikiStatus.VIGENTE);
        wiki(terraria, "https://terraria.fandom.com/es/api.php", "Wiki Terraria (Fandom)", "https://terraria.fandom.com", "/es/wiki/$1", "es", WikiStatus.SIN_MANTENIMIENTO);

        Game pokemon = game("Pokémon", 1996,
                "Serie de RPG para capturar, entrenar y combatir con criaturas.",
                List.of("RPG", "Aventura"), List.of("Nintendo Switch", "Móvil"), platformByName, genreByName);
        wiki(pokemon, "https://www.wikidex.net/api.php", "WikiDex", "https://www.wikidex.net", "/wiki/$1", "es", WikiStatus.VIGENTE);

        Game zelda = game("The Legend of Zelda", 1986,
                "Serie de aventuras en Hyrule con mazmorras, acertijos y exploración.",
                List.of("Aventura", "Acción"), List.of("Nintendo Switch"), platformByName, genreByName);
        wiki(zelda, "https://zeldawiki.wiki/w/api.php", "Zelda Wiki", "https://zeldawiki.wiki", "/wiki/$1", "en", WikiStatus.VIGENTE);
        wiki(zelda, "https://zelda.fandom.com/api.php", "Zeldapedia (Fandom)", "https://zelda.fandom.com", "/wiki/$1", "en", WikiStatus.SIN_MANTENIMIENTO);

        Game isaac = game("The Binding of Isaac", 2014,
                "Roguelike de disparos en sótanos generados al azar.",
                List.of("Roguelike", "Acción"), List.of("PC", "PlayStation", "Xbox", "Nintendo Switch"),
                platformByName, genreByName);
        wiki(isaac, "https://bindingofisaacrebirth.wiki.gg/api.php", "The Binding of Isaac: Rebirth Wiki", "https://bindingofisaacrebirth.wiki.gg", "/wiki/$1", "en", WikiStatus.VIGENTE);
        wiki(isaac, "https://bindingofisaacrebirth.fandom.com/api.php", "Binding of Isaac Wiki (Fandom)", "https://bindingofisaacrebirth.fandom.com", "/wiki/$1", "en", WikiStatus.SIN_MANTENIMIENTO);

        log.info("Se cargaron catálogos de ejemplo: {} juegos y {} wikis", games.count(), wikis.count());
    }

    private Game game(String name, int year, String description, List<String> genreNames, List<String> platformNames,
                      Map<String, Platform> platformByName, Map<String, Genre> genreByName) {
        Game game = new Game();
        game.setName(name);
        game.setReleaseYear(year);
        game.setDescription(description);
        game.setCoverUrl(COVERS.get(name));
        genreNames.forEach(g -> game.getGenres().add(genreByName.get(g)));
        platformNames.forEach(p -> game.getPlatforms().add(platformByName.get(p)));
        return games.save(game);
    }

    private void wiki(Game game, String apiUrl, String siteName, String server, String articlePath, String language,
                      WikiStatus status) {
        WikiSource wiki = new WikiSource();
        wiki.setGame(game);
        wiki.setApiUrl(apiUrl);
        wiki.setSiteName(siteName);
        wiki.setServerUrl(server);
        wiki.setArticlePath(articlePath);
        wiki.setLanguage(language);
        wiki.setStatus(status);
        wiki.setLicense("CC BY-SA");
        wikis.save(wiki);
        game.getSources().add(wiki);
    }
}
