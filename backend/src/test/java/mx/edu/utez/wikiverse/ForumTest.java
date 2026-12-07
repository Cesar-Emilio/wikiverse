package mx.edu.utez.wikiverse;

import com.jayway.jsonpath.JsonPath;
import mx.edu.utez.wikiverse.service.ForumService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Reglas del foro con un cupo pequeño: tres temas en total y uno abierto por persona.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:foro;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "app.forum.max-threads=3",
        "app.forum.max-threads-per-user=1"})
@AutoConfigureMockMvc
class ForumTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private ForumService forumService;

    @Test
    void temasConCupoColaPorPopularidadYCaducidad() throws Exception {
        String admin = login("admin@wikiverse.test", "Admin12345");
        long gameId = id(send(post("/api/admin/games"), admin, """
                {"name":"Juego del foro","genreIds":[],"platformIds":[],"curatorIds":[],"active":true}
                """).andExpect(status().isCreated()));

        String ana = register("ana");
        String beto = register("beto");
        String caro = register("caro");
        String dani = register("dani");

        long anaThread = id(send(post("/api/forum/threads"), ana, thread(gameId, "Mejores semillas", "¿Cuál usan?"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.thread.messageCount").value(1))
                .andExpect(jsonPath("$.thread.lastPreview").value("¿Cuál usan?"))
                .andExpect(jsonPath("$.removed", hasSize(0))), "$.thread.id");

        // Una persona solo puede tener un tema abierto (en esta configuración)
        send(post("/api/forum/threads"), ana, thread(gameId, "Otro tema", "Hola")).andExpect(status().isConflict());

        long betoThread = id(send(post("/api/forum/threads"), beto, thread(gameId, "Jefe final", "Consejos"))
                .andExpect(status().isCreated()), "$.thread.id");
        long caroThread = id(send(post("/api/forum/threads"), caro, thread(gameId, "Speedruns", "Récords"))
                .andExpect(status().isCreated()), "$.thread.id");

        // Respuestas y «me gusta» hacen populares los temas de Ana y Caro
        long reply = id(send(post("/api/forum/threads/" + anaThread + "/messages"), beto, "{\"body\":\"La de hierro\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.canDelete").value(true)));
        send(put("/api/forum/messages/" + reply + "/like"), ana, null)
                .andExpect(jsonPath("$.likeCount").value(1))
                .andExpect(jsonPath("$.liked").value(true));
        send(put("/api/forum/messages/" + reply + "/like"), ana, null).andExpect(jsonPath("$.likeCount").value(1));
        send(put("/api/forum/messages/" + reply + "/like"), beto, null).andExpect(status().isBadRequest());
        send(post("/api/forum/threads/" + caroThread + "/messages"), dani, "{\"body\":\"¡Suerte!\"}")
                .andExpect(status().isCreated());

        send(get("/api/forum/threads/" + anaThread), caro, null)
                .andExpect(jsonPath("$.thread.popularity").value(3))
                .andExpect(jsonPath("$.messages", hasSize(2)))
                .andExpect(jsonPath("$.messages[0].opening").value(true))
                .andExpect(jsonPath("$.messages[0].canDelete").value(false))
                .andExpect(jsonPath("$.messages[1].likeCount").value(1))
                .andExpect(jsonPath("$.canDelete").value(false));

        // Con un tema respondido, su autora ya no puede borrarlo
        send(delete("/api/forum/threads/" + anaThread), ana, null).andExpect(status().isForbidden());
        send(delete("/api/forum/messages/" + reply), caro, null).andExpect(status().isForbidden());

        // El foro está lleno: el tema nuevo entra y sale el menos popular (el de Beto, sin respuestas)
        send(post("/api/forum/threads"), dani, thread(gameId, "Mods", "¿Recomiendan alguno?"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.removed[0]").value("Jefe final"));
        send(get("/api/forum/threads/" + betoThread), beto, null).andExpect(status().isNotFound());
        send(get("/api/forum/threads?gameId=" + gameId), beto, null)
                .andExpect(jsonPath("$.maxThreads").value(3))
                .andExpect(jsonPath("$.threads", hasSize(3)))
                .andExpect(jsonPath("$.myThreads").value(0));

        // El autor del mensaje lo puede quitar y el contador del tema baja
        send(delete("/api/forum/messages/" + reply), beto, null).andExpect(status().isNoContent());
        send(get("/api/forum/threads/" + anaThread), ana, null)
                .andExpect(jsonPath("$.thread.popularity").value(1))
                .andExpect(jsonPath("$.thread.lastPreview").value("¿Cuál usan?"))
                .andExpect(jsonPath("$.canDelete").value(true));

        // El SuperAdmin modera cualquier tema
        send(delete("/api/forum/threads/" + caroThread), admin, null).andExpect(status().isNoContent());

        // Tras 24 horas sin mensajes el tema desaparece, aunque aún no pase la limpieza
        jdbc.update("update forum_threads set last_activity_at = ? where id = ?",
                Timestamp.from(Instant.now().minus(Duration.ofHours(25))), anaThread);
        send(get("/api/forum/threads/" + anaThread), ana, null).andExpect(status().isNotFound());
        send(post("/api/forum/threads/" + anaThread + "/messages"), beto, "{\"body\":\"¿Sigue?\"}")
                .andExpect(status().isNotFound());
        forumService.purgeExpired();
        List<Long> left = jdbc.queryForList("select id from forum_threads where id = ?", Long.class, anaThread);
        if (!left.isEmpty()) {
            throw new AssertionError("El tema caducado debió borrarse");
        }
        // Ana ya puede abrir otro tema
        send(post("/api/forum/threads"), ana, thread(gameId, "De vuelta", "Hola otra vez")).andExpect(status().isCreated());
    }

    private static String thread(long gameId, String title, String body) {
        return """
                {"gameId":%d,"title":"%s","body":"%s"}
                """.formatted(gameId, title, body);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String token, String body) throws Exception {
        request.header("Authorization", "Bearer " + token);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mvc.perform(request);
    }

    private static long id(ResultActions result) throws Exception {
        return id(result, "$.id");
    }

    private static long id(ResultActions result, String path) throws Exception {
        return ((Number) JsonPath.read(result.andReturn().getResponse().getContentAsString(), path)).longValue();
    }

    private String register(String username) throws Exception {
        String body = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"username":"%s","email":"%s@foro.test","password":"Clave12345"}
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
