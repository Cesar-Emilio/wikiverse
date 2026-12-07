package mx.edu.utez.wikiverse.config;

import mx.edu.utez.wikiverse.model.Role;
import mx.edu.utez.wikiverse.model.User;
import mx.edu.utez.wikiverse.repository.UserRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Crea el SuperAdmin inicial a partir de variables de entorno si todavía no existe ninguno.
 */
@Component
public class SuperAdminSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SuperAdminSeeder.class);

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String email;
    private final String password;

    public SuperAdminSeeder(UserRepository users, PasswordEncoder passwordEncoder,
                            @Value("${app.superadmin.username}") String username,
                            @Value("${app.superadmin.email}") String email,
                            @Value("${app.superadmin.password}") String password) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.username = username;
        this.email = email;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.existsByRole(Role.SUPERADMIN)) {
            return;
        }
        if (email.isBlank() || password.isBlank()) {
            log.warn("No existe un SuperAdmin y no se definieron SUPERADMIN_EMAIL / SUPERADMIN_PASSWORD");
            return;
        }
        users.save(new User(username, email.toLowerCase(), passwordEncoder.encode(password), Role.SUPERADMIN));
        log.info("SuperAdmin inicial creado: {}", email);
    }
}
