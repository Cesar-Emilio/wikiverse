package mx.edu.utez.wikiverse;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Rol Moderador: borra contenido en todo el foro y suspende a quien no respeta las reglas.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:moderacion;MODE=MySQL;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class ModerationTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void moderadorSuspendeQuitaContenidoYLevantaLaSuspension() throws Exception {
        String admin = login("admin@wikiverse.test", "Admin12345");
        long gameId = id(send(post("/api/admin/games"), admin, """
                {"name":"Juego moderado","genreIds":[],"platformIds":[],"curatorIds":[],"active":true}
                """).andExpect(status().isCreated()));

        long modId = userId(register("mod"));
        send(patch("/api/admin/users/" + modId), admin, "{\"role\":\"MODERADOR\",\"active\":true}")
                .andExpect(jsonPath("$.role").value("MODERADOR"));
        String mod = login("mod@moderacion.test", "Clave12345");
        String ana = token(register("ana"));
        String betoBody = register("beto");
        String beto = token(betoBody);
        long betoId = userId(betoBody);

        // Un jugador no entra a la moderación
        send(get("/api/moderation/bans"), ana, null).andExpect(status().isForbidden());

        long anaThread = id(send(post("/api/forum/threads"), ana, thread(gameId, "Dudas", "Hola"))
                .andExpect(status().isCreated()), "$.thread.id");
        long reply = id(send(post("/api/forum/threads/" + anaThread + "/messages"), beto, "{\"body\":\"Spam\"}")
                .andExpect(status().isCreated()));
        send(put("/api/forum/messages/" + reply + "/like"), ana, null).andExpect(status().isOk());
        send(post("/api/forum/threads"), beto, thread(gameId, "Más spam", "Compra aquí")).andExpect(status().isCreated());

        // El moderador ve que puede suspender a Beto; Ana no
        send(get("/api/forum/threads/" + anaThread), mod, null)
                .andExpect(jsonPath("$.canModerate").value(true))
                .andExpect(jsonPath("$.messages[1].canBan").value(true))
                .andExpect(jsonPath("$.messages[1].canDelete").value(true));
        send(get("/api/forum/threads/" + anaThread), ana, null)
                .andExpect(jsonPath("$.messages[1].canBan").value(false));
        send(get("/api/forum/threads"), mod, null).andExpect(jsonPath("$.moderator").value(true));

        // Nadie suspende al SuperAdmin ni a sí mismo
        send(post("/api/moderation/bans"), mod, ban("superadmin", 24, false)).andExpect(status().isForbidden());
        send(post("/api/moderation/bans"), mod, ban("mod", 24, false)).andExpect(status().isForbidden());

        // Suspensión de 24 h que quita su tema y su respuesta
        send(post("/api/moderation/bans"), mod, ban("beto", 24, true))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ban.username").value("beto"))
                .andExpect(jsonPath("$.ban.moderatorName").value("mod"))
                .andExpect(jsonPath("$.removedThreads").value(1))
                .andExpect(jsonPath("$.removedMessages").value(1));
        send(get("/api/forum/threads/" + anaThread), ana, null)
                .andExpect(jsonPath("$.messages", hasSize(1)))
                .andExpect(jsonPath("$.thread.messageCount").value(1))
                .andExpect(jsonPath("$.thread.likeCount").value(0))
                .andExpect(jsonPath("$.thread.lastAuthor").value("ana"));
        send(get("/api/forum/threads"), ana, null).andExpect(jsonPath("$.threads", hasSize(1)));

        // Suspendido: puede leer, pero no escribir ni dar «me gusta»
        send(get("/api/forum/threads"), beto, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ban.reason").value("No respeta las reglas"));
        send(post("/api/forum/threads/" + anaThread + "/messages"), beto, "{\"body\":\"Hola\"}")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("suspendido")));
        send(post("/api/forum/threads"), beto, thread(gameId, "Otro", "Hola")).andExpect(status().isForbidden());
        long anaOpening = id(send(get("/api/forum/threads/" + anaThread), ana, null), "$.messages[0].id");
        send(put("/api/forum/messages/" + anaOpening + "/like"), beto, null).andExpect(status().isForbidden());

        send(get("/api/moderation/bans"), mod, null).andExpect(jsonPath("$", hasSize(1)));

        // Al levantar la suspensión vuelve a participar
        send(delete("/api/moderation/bans/" + betoId), mod, null).andExpect(status().isNoContent());
        send(get("/api/forum/threads"), beto, null).andExpect(jsonPath("$.ban").value(nullValue()));
        send(post("/api/forum/threads"), beto, thread(gameId, "Perdón", "Ya me porto bien")).andExpect(status().isCreated());

        // Suspensión permanente: sin fecha de fin
        send(post("/api/moderation/bans"), mod, ban("beto", null, false))
                .andExpect(jsonPath("$.ban.expiresAt").value(nullValue()))
                .andExpect(jsonPath("$.removedThreads").value(0));

        // Un moderador no suspende a otro moderador; el SuperAdmin sí
        long otherModId = userId(register("mod2"));
        send(patch("/api/admin/users/" + otherModId), admin, "{\"role\":\"MODERADOR\",\"active\":true}")
                .andExpect(status().isOk());
        send(post("/api/moderation/bans"), mod, ban("mod2", 24, false)).andExpect(status().isForbidden());
        send(post("/api/moderation/bans"), admin, ban("mod2", 24, false)).andExpect(status().isCreated());
    }

    private static String ban(String username, Integer hours, boolean removeContent) {
        return """
                {"username":"%s","hours":%s,"reason":"No respeta las reglas","removeContent":%s}
                """.formatted(username, hours, removeContent);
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

    private static String token(String session) {
        return JsonPath.read(session, "$.token");
    }

    private static long userId(String session) {
        return ((Number) JsonPath.read(session, "$.user.id")).longValue();
    }

    private String register(String username) throws Exception {
        return mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                        {"username":"%s","email":"%s@moderacion.test","password":"Clave12345"}
                        """.formatted(username, username)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
    }

    private String login(String email, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }
}
