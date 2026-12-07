package mx.edu.utez.wikiverse.repository;

import mx.edu.utez.wikiverse.model.Role;
import mx.edu.utez.wikiverse.model.User;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    Optional<User> findByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByRole(Role role);

    List<User> findByRoleAndActiveTrueOrderByUsernameAsc(Role role);
}
