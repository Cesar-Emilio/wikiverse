package mx.edu.utez.wikiverse.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * Reglas del foro.
 *
 * @param lifetime          tiempo sin mensajes nuevos tras el cual un tema desaparece
 * @param maxThreads        temas activos que caben en el foro; al llenarse se saca al menos popular
 * @param maxThreadsPerUser temas activos que puede tener abiertos una misma persona
 */
@ConfigurationProperties("app.forum")
public record ForumProperties(
        @DefaultValue("24h") Duration lifetime,
        @DefaultValue("30") int maxThreads,
        @DefaultValue("2") int maxThreadsPerUser) {
}
