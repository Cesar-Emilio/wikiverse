package mx.edu.utez.wikiverse.config;

import mx.edu.utez.wikiverse.model.Game;
import mx.edu.utez.wikiverse.model.Genre;
import mx.edu.utez.wikiverse.model.Platform;
import mx.edu.utez.wikiverse.model.WikiSource;
import mx.edu.utez.wikiverse.model.WikiStatus;
import mx.edu.utez.wikiverse.repository.GameRepository;
import mx.edu.utez.wikiverse.repository.GenreRepository;
import mx.edu.utez.wikiverse.repository.PlatformRepository;
import mx.edu.utez.wikiverse.repository.WikiSourceRepository;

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
    private static final Map<String, String> COVERS = Map.ofEntries(
            Map.entry("Minecraft", "https://static.wikia.nocookie.net/minecraft_es_gamepedia/images/c/cc/Minecraft_Java_%26_Bedrock_2024_key_art.jpg/revision/latest/scale-to-width-down/640?cb=20250228231939"),
            Map.entry("Terraria", steam(105600)),
            Map.entry("Pokémon", "https://images.wikidexcdn.net/mwuploads/wikidex/4/4d/latest/20260209133323/Logo_de_Pok%C3%A9mon.svg"),
            Map.entry("The Legend of Zelda", "https://static.wikia.nocookie.net/zelda_gamepedia_en/images/6/60/TLoZ_English_Logo.png/revision/latest/scale-to-width-down/640?cb=20170127011154"),
            Map.entry("The Binding of Isaac", steam(250900)),
            Map.entry("Stardew Valley", steam(413150)),
            Map.entry("Hollow Knight", steam(367520)),
            Map.entry("Slay the Spire", steam(646570)),
            Map.entry("Dead Cells", steam(588650)),
            Map.entry("Don't Starve Together", steam(322330)),
            Map.entry("Risk of Rain 2", steam(632360)),
            Map.entry("Factorio", steam(427520)),
            Map.entry("Oxygen Not Included", steam(457140)),
            Map.entry("Path of Exile", steam(238960)),
            Map.entry("Team Fortress 2", steam(440)),
            Map.entry("Portal 2", steam(620)),
            Map.entry("Undertale", steam(391540)),
            Map.entry("Elden Ring", steam(1245620)),
            Map.entry("Hades", steam(1145360)));

    private static String steam(int appId) {
        return "https://cdn.cloudflare.steamstatic.com/steam/apps/" + appId + "/header.jpg";
    }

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
        for (String name : List.of("Sandbox", "Supervivencia", "Aventura", "RPG", "Roguelike", "Acción",
                "Metroidvania", "Estrategia", "Simulación", "Shooter", "Puzles")) {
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

        List<String> consoles = List.of("PC", "PlayStation", "Xbox", "Nintendo Switch");
        List<String> everywhere = List.of("PC", "PlayStation", "Xbox", "Nintendo Switch", "Móvil");

        // La wiki oficial en español bloquea a los clientes automáticos; la de Fandom en español sí responde
        Game stardew = game("Stardew Valley", 2016,
                "Granja, pesca, minería y amistades en un pueblo tranquilo.",
                List.of("Simulación", "RPG"), everywhere, platformByName, genreByName);
        wiki(stardew, "https://stardewvalley.fandom.com/es/api.php", "Wikia Stardew Valley", "https://stardewvalley.fandom.com", "/es/wiki/$1", "es", WikiStatus.VIGENTE);

        Game hollowKnight = game("Hollow Knight", 2017,
                "Metroidvania en un reino de insectos en ruinas lleno de secretos y jefes.",
                List.of("Metroidvania", "Acción", "Aventura"), consoles, platformByName, genreByName);
        wiki(hollowKnight, "https://hollowknight.fandom.com/es/api.php", "Hollow Knight Wiki", "https://hollowknight.fandom.com", "/es/wiki/$1", "es", WikiStatus.VIGENTE);

        Game slay = game("Slay the Spire", 2019,
                "Roguelike de construir mazos de cartas mientras escalas una torre.",
                List.of("Roguelike", "Estrategia"), everywhere, platformByName, genreByName);
        wiki(slay, "https://slaythespire.wiki.gg/api.php", "Slay the Spire Wiki", "https://slaythespire.wiki.gg", "/wiki/$1", "en", WikiStatus.VIGENTE);
        wiki(slay, "https://slay-the-spire.fandom.com/api.php", "Slay the Spire Wiki (Fandom)", "https://slay-the-spire.fandom.com", "/wiki/$1", "en", WikiStatus.SIN_MANTENIMIENTO);

        Game deadCells = game("Dead Cells", 2018,
                "Roguelite de acción con estructura de metroidvania y armas por desbloquear.",
                List.of("Roguelike", "Metroidvania", "Acción"), everywhere, platformByName, genreByName);
        wiki(deadCells, "https://deadcells.wiki.gg/api.php", "Dead Cells Wiki", "https://deadcells.wiki.gg", "/wiki/$1", "en", WikiStatus.VIGENTE);
        wiki(deadCells, "https://deadcells.fandom.com/api.php", "Dead Cells Wiki (Fandom)", "https://deadcells.fandom.com", "/wiki/$1", "en", WikiStatus.SIN_MANTENIMIENTO);

        Game dontStarve = game("Don't Starve Together", 2016,
                "Supervivencia cooperativa en un mundo extraño donde el hambre y la cordura cuentan.",
                List.of("Supervivencia", "Aventura"), consoles, platformByName, genreByName);
        wiki(dontStarve, "https://dontstarve.wiki.gg/api.php", "Don't Starve Wiki", "https://dontstarve.wiki.gg", "/wiki/$1", "en", WikiStatus.VIGENTE);

        Game riskOfRain = game("Risk of Rain 2", 2020,
                "Roguelike de disparos en tercera persona que se vuelve más difícil con el tiempo.",
                List.of("Roguelike", "Shooter", "Acción"), consoles, platformByName, genreByName);
        wiki(riskOfRain, "https://riskofrain2.wiki.gg/api.php", "Risk of Rain 2 Wiki", "https://riskofrain2.wiki.gg", "/wiki/$1", "en", WikiStatus.VIGENTE);
        wiki(riskOfRain, "https://riskofrain2.fandom.com/api.php", "Risk of Rain 2 Wiki (Fandom)", "https://riskofrain2.fandom.com", "/wiki/$1", "en", WikiStatus.SIN_MANTENIMIENTO);

        Game factorio = game("Factorio", 2020,
                "Construye y automatiza fábricas cada vez más grandes en un planeta hostil.",
                List.of("Estrategia", "Simulación"), List.of("PC", "Nintendo Switch"), platformByName, genreByName);
        wiki(factorio, "https://wiki.factorio.com/api.php", "Official Factorio Wiki", "https://wiki.factorio.com", "/$1", "en", WikiStatus.VIGENTE);

        Game oxygen = game("Oxygen Not Included", 2019,
                "Administra una colonia subterránea cuidando el oxígeno, la comida y la temperatura.",
                List.of("Simulación", "Supervivencia"), List.of("PC"), platformByName, genreByName);
        wiki(oxygen, "https://oxygennotincluded.wiki.gg/api.php", "Oxygen Not Included Wiki", "https://oxygennotincluded.wiki.gg", "/wiki/$1", "en", WikiStatus.VIGENTE);
        wiki(oxygen, "https://oxygennotincluded.fandom.com/api.php", "Oxygen Not Included Wiki (Fandom)", "https://oxygennotincluded.fandom.com", "/wiki/$1", "en", WikiStatus.SIN_MANTENIMIENTO);

        Game poe = game("Path of Exile", 2013,
                "RPG de acción gratuito con un árbol de habilidades enorme y botín sin fin.",
                List.of("RPG", "Acción"), List.of("PC", "PlayStation", "Xbox"), platformByName, genreByName);
        wiki(poe, "https://www.poewiki.net/w/api.php", "Path of Exile Wiki", "https://www.poewiki.net", "/wiki/$1", "en", WikiStatus.VIGENTE);

        Game tf2 = game("Team Fortress 2", 2007,
                "Shooter en equipos con nueve clases muy distintas entre sí.",
                List.of("Shooter", "Acción"), List.of("PC"), platformByName, genreByName);
        wiki(tf2, "https://wiki.teamfortress.com/w/api.php", "Team Fortress Wiki", "https://wiki.teamfortress.com", "/wiki/$1", "en", WikiStatus.VIGENTE);

        Game portal = game("Portal 2", 2011,
                "Acertijos con portales en los laboratorios de Aperture Science.",
                List.of("Puzles", "Aventura"), consoles, platformByName, genreByName);
        wiki(portal, "https://theportalwiki.com/w/api.php", "Portal Wiki", "https://theportalwiki.com", "/wiki/$1", "en", WikiStatus.VIGENTE);

        Game undertale = game("Undertale", 2015,
                "RPG en el que puedes perdonar a cada monstruo en lugar de pelear.",
                List.of("RPG", "Aventura"), consoles, platformByName, genreByName);
        wiki(undertale, "https://undertale.fandom.com/es/api.php", "Wikia Undertale", "https://undertale.fandom.com", "/es/wiki/$1", "es", WikiStatus.VIGENTE);

        Game eldenRing = game("Elden Ring", 2022,
                "RPG de acción en un mundo abierto lleno de jefes desafiantes.",
                List.of("RPG", "Acción", "Aventura"), List.of("PC", "PlayStation", "Xbox"), platformByName, genreByName);
        wiki(eldenRing, "https://eldenring.fandom.com/es/api.php", "Wiki Elden Ring", "https://eldenring.fandom.com", "/es/wiki/$1", "es", WikiStatus.VIGENTE);

        Game hades = game("Hades", 2020,
                "Roguelike de acción: escapa del inframundo con la ayuda de los dioses del Olimpo.",
                List.of("Roguelike", "Acción"), consoles, platformByName, genreByName);
        wiki(hades, "https://hades.wiki.gg/api.php", "Hades Wiki", "https://hades.wiki.gg", "/wiki/$1", "en", WikiStatus.VIGENTE);
        wiki(hades, "https://hades.fandom.com/api.php", "Hades Wiki (Fandom)", "https://hades.fandom.com", "/wiki/$1", "en", WikiStatus.SIN_MANTENIMIENTO);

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
