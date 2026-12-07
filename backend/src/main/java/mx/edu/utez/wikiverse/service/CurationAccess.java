package mx.edu.utez.wikiverse.service;

import mx.edu.utez.wikiverse.model.Game;
import mx.edu.utez.wikiverse.repository.GameRepository;
import mx.edu.utez.wikiverse.model.WikiSource;
import mx.edu.utez.wikiverse.repository.WikiSourceRepository;
import mx.edu.utez.wikiverse.exception.ApiException;
import mx.edu.utez.wikiverse.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Reglas de quién puede editar el contenido de un juego: el SuperAdmin puede con todos
 * y cada curador solo con los juegos que tiene asignados.
 */
@Component
public class CurationAccess {

    private final GameRepository games;
    private final WikiSourceRepository sources;

    public CurationAccess(GameRepository games, WikiSourceRepository sources) {
        this.games = games;
        this.sources = sources;
    }

    public List<Game> manageableGames(Jwt jwt) {
        return CurrentUser.isSuperAdmin(jwt)
                ? games.findByActiveTrueOrderByNameAsc()
                : games.findActiveCuratedBy(CurrentUser.id(jwt));
    }

    public boolean canManage(Game game, Jwt jwt) {
        return CurrentUser.isSuperAdmin(jwt) || game.isCuratedBy(CurrentUser.id(jwt));
    }

    public Game requireManageable(Long gameId, Jwt jwt) {
        Game game = games.findById(gameId).orElseThrow(() -> ApiException.notFound("El juego no existe"));
        requireManageable(game, jwt);
        return game;
    }

    public void requireManageable(Game game, Jwt jwt) {
        if (!canManage(game, jwt)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "No tienes asignado este juego");
        }
    }

    /** La wiki elegida debe ser de ese mismo juego y estar activa. */
    public WikiSource requireSourceOf(Long sourceId, Game game) {
        return sources.findById(sourceId)
                .filter(source -> source.isActive() && source.getGame().getId().equals(game.getId()))
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST,
                        "La wiki elegida no pertenece a " + game.getName()));
    }
}
