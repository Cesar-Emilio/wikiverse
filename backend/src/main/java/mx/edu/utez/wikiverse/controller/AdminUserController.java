package mx.edu.utez.wikiverse.controller;

import mx.edu.utez.wikiverse.dto.UserResponse;
import mx.edu.utez.wikiverse.model.Role;
import mx.edu.utez.wikiverse.model.User;
import mx.edu.utez.wikiverse.repository.UserRepository;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import mx.edu.utez.wikiverse.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Gestión de usuarios para el SuperAdmin: consultar cuentas, asignar roles y activar/desactivar.
 */
@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    private final UserRepository users;

    public AdminUserController(UserRepository users) {
        this.users = users;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<UserResponse> list() {
        return users.findAll().stream().map(UserResponse::from).toList();
    }

    @PatchMapping("/{id}")
    @Transactional
    public UserResponse update(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest request,
                               @AuthenticationPrincipal Jwt jwt) {
        User user = users.findById(id).orElseThrow(() -> ApiException.notFound("El usuario no existe"));
        boolean isSelf = user.getEmail().equalsIgnoreCase(jwt.getSubject());
        if (isSelf && (request.role() != Role.SUPERADMIN || !request.active())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "No puedes quitarte el rol ni desactivar tu propia cuenta");
        }
        user.setRole(request.role());
        user.setActive(request.active());
        return UserResponse.from(user);
    }

    public record UpdateUserRequest(
            @NotNull(message = "El rol es obligatorio") Role role,
            @NotNull(message = "Indica si la cuenta está activa") Boolean active) {
    }
}
