package mx.edu.utez.wikiverse.user;

import java.time.Instant;

public record UserResponse(Long id, String username, String email, Role role, boolean active, Instant createdAt) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getEmail(), user.getRole(),
                user.isActive(), user.getCreatedAt());
    }
}
