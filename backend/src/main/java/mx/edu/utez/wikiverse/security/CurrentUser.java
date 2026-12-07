package mx.edu.utez.wikiverse.security;

import mx.edu.utez.wikiverse.exception.ApiException;

import mx.edu.utez.wikiverse.security.TokenService;
import mx.edu.utez.wikiverse.model.Role;
import mx.edu.utez.wikiverse.model.User;
import mx.edu.utez.wikiverse.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/**
 * Obtiene el usuario de la sesión a partir del token y rechaza las cuentas desactivadas.
 */
@Component
public class CurrentUser {

    private final UserRepository users;

    public CurrentUser(UserRepository users) {
        this.users = users;
    }

    public static Long id(Jwt jwt) {
        Object claim = jwt.getClaim(TokenService.USER_ID_CLAIM);
        if (claim instanceof Number number) {
            return number.longValue();
        }
        throw new ApiException(HttpStatus.UNAUTHORIZED, "La sesión no es válida");
    }

    public static boolean isSuperAdmin(Jwt jwt) {
        return Role.SUPERADMIN.name().equals(jwt.getClaimAsString(TokenService.ROLE_CLAIM));
    }

    public User require(Jwt jwt) {
        return users.findById(id(jwt))
                .filter(User::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "La sesión ya no es válida"));
    }
}
