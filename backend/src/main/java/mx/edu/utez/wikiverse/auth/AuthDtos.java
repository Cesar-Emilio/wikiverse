package mx.edu.utez.wikiverse.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import mx.edu.utez.wikiverse.user.UserResponse;

import java.time.Instant;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank(message = "El correo es obligatorio")
            @Email(message = "El correo no tiene un formato válido")
            String email,

            @NotBlank(message = "La contraseña es obligatoria")
            String password) {
    }

    public record RegisterRequest(
            @NotBlank(message = "El nombre de usuario es obligatorio")
            @Size(min = 3, max = 30, message = "El nombre de usuario debe tener entre 3 y 30 caracteres")
            @Pattern(regexp = "^[A-Za-z0-9_.-]+$",
                    message = "El nombre de usuario solo puede tener letras, números, punto, guion y guion bajo")
            String username,

            @NotBlank(message = "El correo es obligatorio")
            @Email(message = "El correo no tiene un formato válido")
            @Size(max = 120, message = "El correo es demasiado largo")
            String email,

            @NotBlank(message = "La contraseña es obligatoria")
            @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
            @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$",
                    message = "La contraseña debe incluir al menos una letra y un número")
            String password) {
    }

    public record AuthResponse(String token, Instant expiresAt, UserResponse user) {
    }
}
