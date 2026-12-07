package mx.edu.utez.wikiverse;

import com.jayway.jsonpath.JsonPath;
import mx.edu.utez.wikiverse.client.MediaWikiClient;
import mx.edu.utez.wikiverse.client.MediaWikiClient.ParsedPage;
import mx.edu.utez.wikiverse.client.MediaWikiClient.SearchHit;
import mx.edu.utez.wikiverse.client.MediaWikiClient.SiteInfo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Recorre los flujos principales: catálogos del SuperAdmin, búsqueda y lectura de wikis,
 * biblioteca del jugador y contenido del curador. La wiki se simula para no depender de internet.
 */
@SpringBootTest
@AutoConfigureMockMvc
class WikiverseFlowTest {

    private static final String API = "https://prueba.wiki.test/api.php";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private MediaWikiClient wikiClient;

    @Test
    void flujoCompletoDeCatalogosBusquedaBibliotecaYCuraduria() throws Exception {
        String admin = login("admin@wikiverse.test", "Admin12345");
        String suffix = UUID.randomUUID().toString().substring(0, 6);

        // --- Catálogos del SuperAdmin ---
        long platformId = id(send(post("/api/admin/platforms"), admin, "{\"name\":\"PC " + suffix + "\"}")
                .andExpect(status().isCreated()));
        send(post("/api/admin/platforms"), admin, "{\"name\":\"pc " + suffix + "\"}").andExpect(status().isConflict());
        long genreId = id(send(post("/api/admin/genres"), admin, "{\"name\":\"Sandbox " + suffix + "\"}")
                .andExpect(status().isCreated()));

        long gameId = id(send(post("/api/admin/games"), admin, """
                {"name":"Juego %s","description":"De prueba","releaseYear":2020,
                 "genreIds":[%d],"platformIds":[%d],"curatorIds":[],"active":true}
                """.formatted(suffix, genreId, platformId)).andExpect(status().isCreated()));

        send(delete("/api/admin/platforms/" + platformId), admin, null).andExpect(status().isConflict());

        when(wikiClient.siteInfo(API)).thenReturn(new SiteInfo("Wiki de prueba", "https://prueba.wiki.test", "/wiki/$1", "es"));
        String wikiUrl = API.replace("prueba", "prueba-" + suffix);
        when(wikiClient.siteInfo(wikiUrl)).thenReturn(new SiteInfo("Wiki de prueba", "https://prueba.wiki.test", "/wiki/$1", "es"));
        long sourceId = id(send(post("/api/admin/wikis"), admin, """
                {"gameId":%d,"apiUrl":"%s","status":"VIGENTE","license":"CC BY-SA","active":true}
                """.formatted(gameId, wikiUrl)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.siteName").value("Wiki de prueba"))
                .andExpect(jsonPath("$.host").value("prueba.wiki.test")));

        send(post("/api/admin/wikis"), admin, """
                {"gameId":%d,"apiUrl":"http://inseguro.test/api.php","status":"VIGENTE","license":"CC BY-SA","active":true}
                """.formatted(gameId)).andExpect(status().isBadRequest());

        // --- Jugador: búsqueda, lectura limpia y biblioteca ---
        String player = register("jugador" + suffix);
        send(get("/api/admin/games"), player, null).andExpect(status().isForbidden());

        when(wikiClient.search(eq(wikiUrl), eq("dragon"), anyInt()))
                .thenReturn(List.of(new SearchHit("Dragón", "El <span class=\"searchmatch\">dragón</span> final")));
        send(get("/api/wiki/search?q=dragon&gameId=" + gameId), player, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sources[0].results[0].title").value("Dragón"))
                .andExpect(jsonPath("$.sources[0].results[0].snippet").value("El dragón final"));

        // Solo en el título: se usa el prefijo intitle: de CirrusSearch
        when(wikiClient.search(eq(wikiUrl), eq("intitle:dragon"), eq(10)))
                .thenReturn(List.of(new SearchHit("Dragón negro", "")));
        send(get("/api/wiki/search?q=dragon&match=title&limit=10&gameId=" + gameId + "&gameId=999999"), player, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.query").value("dragon"))
                .andExpect(jsonPath("$.sources.length()").value(1))
                .andExpect(jsonPath("$.sources[0].results[0].title").value("Dragón negro"));

        when(wikiClient.parse(eq(wikiUrl), anyString())).thenReturn(new ParsedPage("Dragón", "<i>Dragón</i>", """
                <p onclick="robar()">Jefe final.<script>alert(1)</script></p>
                <a href="/wiki/Espada_de_diamante">Espada</a>
                <img src="/images/dragon.png">
                """));
        send(get("/api/wiki/sources/" + sourceId + "/page?title=Dragón"), player, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayTitle").value("Dragón"))
                .andExpect(jsonPath("$.html", not(containsString("<script"))))
                .andExpect(jsonPath("$.html", not(containsString("onclick"))))
                .andExpect(jsonPath("$.html", containsString("/pages/lectura/lector.html?fuente=" + sourceId + "&amp;titulo=Espada+de+diamante")))
                .andExpect(jsonPath("$.html", containsString("https://prueba.wiki.test/images/dragon.png")))
                .andExpect(jsonPath("$.originalUrl").value("https://prueba.wiki.test/wiki/Drag%C3%B3n"))
                .andExpect(jsonPath("$.imageUrl").value("https://prueba.wiki.test/images/dragon.png"));

        // El historial guarda la imagen de la página y el juego al que pertenece
        send(post("/api/me/history"), player, "{\"sourceId\":%d,\"title\":\"Dragón\"}".formatted(sourceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imageUrl").value("https://prueba.wiki.test/images/dragon.png"))
                .andExpect(jsonPath("$.gameName").value("Juego " + suffix));
        send(post("/api/me/history"), player, "{\"sourceId\":%d,\"title\":\"Dragón\"}".formatted(sourceId))
                .andExpect(status().isOk());
        send(get("/api/me/history"), player, null)
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].displayTitle").value("Dragón"));

        long savedId = id(send(post("/api/me/saved"), player, "{\"sourceId\":%d,\"title\":\"Dragón\"}".formatted(sourceId))
                .andExpect(status().isCreated()));
        send(get("/api/me/saved"), player, null).andExpect(jsonPath("$[0].title").value("Dragón"));
        send(put("/api/me/games/" + gameId), player, null).andExpect(status().isNoContent());
        send(get("/api/games/" + gameId), player, null).andExpect(jsonPath("$.game.followed").value(true));

        // --- Curador: solo puede editar los juegos asignados ---
        String curatorName = "curador" + suffix;
        register(curatorName);
        long curatorId = userIdByName(admin, curatorName);
        send(patch("/api/admin/users/" + curatorId), admin, "{\"role\":\"CURADOR\",\"active\":true}")
                .andExpect(status().isOk());
        String curator = login(curatorName + "@prueba.test", "Clave12345");

        String guideBody = """
                {"gameId":%d,"title":"Ruta al jefe","summary":"Paso a paso","published":true,
                 "steps":[{"sourceId":%d,"pageTitle":"Dragón","note":"Lleva arco"}]}
                """.formatted(gameId, sourceId);
        send(post("/api/curator/guides"), curator, guideBody).andExpect(status().isForbidden());

        send(put("/api/admin/games/" + gameId), admin, """
                {"name":"Juego %s","description":"De prueba","releaseYear":2020,
                 "genreIds":[%d],"platformIds":[%d],"curatorIds":[%d],"active":true}
                """.formatted(suffix, genreId, platformId, curatorId)).andExpect(status().isOk());

        long guideId = id(send(post("/api/curator/guides"), curator, guideBody).andExpect(status().isCreated()));
        long checklistId = id(send(post("/api/curator/checklists"), curator, """
                {"gameId":%d,"title":"Jefes","published":true,
                 "items":[{"label":"Dragón","sourceId":%d,"pageTitle":"Dragón"},{"label":"Wither"}]}
                """.formatted(gameId, sourceId)).andExpect(status().isCreated()));
        send(post("/api/curator/featured"), curator, """
                {"gameId":%d,"sourceId":%d,"pageTitle":"Dragón","note":"Lo más buscado"}
                """.formatted(gameId, sourceId)).andExpect(status().isCreated());

        // --- El jugador consume el contenido curado ---
        send(get("/api/guides/" + guideId), player, null)
                .andExpect(jsonPath("$.steps[0].note").value("Lleva arco"));
        String checklist = send(get("/api/checklists/" + checklistId), player, null)
                .andReturn().getResponse().getContentAsString();
        long itemId = ((Number) JsonPath.read(checklist, "$.items[0].id")).longValue();
        send(put("/api/checklists/" + checklistId + "/items/" + itemId + "/progress"), player, "{\"done\":true}")
                .andExpect(status().isNoContent());
        send(get("/api/games/" + gameId), player, null)
                .andExpect(jsonPath("$.guides[0].title").value("Ruta al jefe"))
                .andExpect(jsonPath("$.checklists[0].doneCount").value(1))
                .andExpect(jsonPath("$.featured[0].pageTitle").value("Dragón"));

        // Recomendaciones: lo destacado que aún no ha leído y las guías de los juegos que sigue
        send(post("/api/curator/featured"), curator, """
                {"gameId":%d,"sourceId":%d,"pageTitle":"Espada de diamante","note":"Para empezar"}
                """.formatted(gameId, sourceId)).andExpect(status().isCreated());
        send(get("/api/me/recommendations"), player, null)
                .andExpect(jsonPath("$.personalized").value(true))
                .andExpect(jsonPath("$.pages.length()").value(1))
                .andExpect(jsonPath("$.pages[0].title").value("Espada de diamante"))
                .andExpect(jsonPath("$.content[?(@.kind == 'GUIA')].title").value("Ruta al jefe"));

        send(delete("/api/me/history"), player, null).andExpect(status().isNoContent());
        send(get("/api/me/history"), player, null).andExpect(jsonPath("$.length()").value(0));

        // Editar la checklist conserva el progreso de los elementos que siguen existiendo
        send(put("/api/curator/checklists/" + checklistId), curator, """
                {"gameId":%d,"title":"Jefes","published":true,
                 "items":[{"id":%d,"label":"Dragón del End"},{"label":"Guardián"}]}
                """.formatted(gameId, itemId)).andExpect(status().isOk());
        send(get("/api/checklists/" + checklistId), player, null)
                .andExpect(jsonPath("$.items[0].done").value(true))
                .andExpect(jsonPath("$.items[1].done").value(false));

        send(delete("/api/me/saved/" + savedId), player, null).andExpect(status().isNoContent());
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String token, String body) throws Exception {
        request.header("Authorization", "Bearer " + token);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mvc.perform(request);
    }

    private static long id(ResultActions result) throws Exception {
        return ((Number) JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id")).longValue();
    }

    private long userIdByName(String adminToken, String username) throws Exception {
        String body = send(get("/api/admin/users"), adminToken, null).andReturn().getResponse().getContentAsString();
        List<Number> ids = JsonPath.read(body, "$[?(@.username == '" + username + "')].id");
        return ids.getFirst().longValue();
    }

    private String register(String username) throws Exception {
        String body = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"username":"%s","email":"%s@prueba.test","password":"Clave12345"}
                        """.formatted(username, username)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private String login(String email, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }
}
