package mx.edu.utez.wikiverse.auth;

import mx.edu.utez.wikiverse.auth.AuthDtos.AuthResponse;
import mx.edu.utez.wikiverse.auth.AuthDtos.LoginRequest;
import mx.edu.utez.wikiverse.auth.AuthDtos.RegisterRequest;
import mx.edu.utez.wikiverse.common.ApiException;
import mx.edu.utez.wikiverse.security.TokenService;
import mx.edu.utez.wikiverse.security.TokenService.IssuedToken;
import mx.edu.utez.wikiverse.user.Role;
import mx.edu.utez.wikiverse.user.User;
import mx.edu.utez.wikiverse.user.UserRepository;
import mx.edu.utez.wikiverse.user.UserResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final String INVALID_CREDENTIALS = "Correo o contraseña incorrectos";

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, TokenService tokenService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = users.findByEmailIgnoreCase(request.email().trim())
                .filter(found -> passwordEncoder.matches(request.password(), found.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, INVALID_CREDENTIALS));
        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Tu cuenta está desactivada");
        }
        return buildResponse(user);
    }

    /**
     * El registro público siempre crea jugadores; los curadores los asigna el SuperAdmin.
     */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        String username = request.username().trim();
        if (users.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("Ya existe una cuenta con ese correo");
        }
        if (users.existsByUsernameIgnoreCase(username)) {
            throw ApiException.conflict("Ese nombre de usuario ya está en uso");
        }
        User user = users.save(new User(username, email, passwordEncoder.encode(request.password()), Role.JUGADOR));
        return buildResponse(user);
    }

    @Transactional(readOnly = true)
    public UserResponse currentUser(String email) {
        return users.findByEmailIgnoreCase(email)
                .filter(User::isActive)
                .map(UserResponse::from)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "La sesión ya no es válida"));
    }

    private AuthResponse buildResponse(User user) {
        IssuedToken token = tokenService.issue(user);
        return new AuthResponse(token.value(), token.expiresAt(), UserResponse.from(user));
    }
}
