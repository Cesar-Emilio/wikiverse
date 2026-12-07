package mx.edu.utez.wikiverse.controller;

import jakarta.validation.Valid;
import mx.edu.utez.wikiverse.dto.ModerationDtos.BanRequest;
import mx.edu.utez.wikiverse.dto.ModerationDtos.BanResult;
import mx.edu.utez.wikiverse.dto.ModerationDtos.BanView;
import mx.edu.utez.wikiverse.service.ModerationService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Moderación del foro (rol Moderador y SuperAdmin): suspender y levantar suspensiones. */
@RestController
@RequestMapping("/api/moderation")
public class ModerationController {

    private final ModerationService moderation;

    public ModerationController(ModerationService moderation) {
        this.moderation = moderation;
    }

    @GetMapping("/bans")
    public List<BanView> bans() {
        return moderation.activeBans();
    }

    @PostMapping("/bans")
    @ResponseStatus(HttpStatus.CREATED)
    public BanResult ban(@Valid @RequestBody BanRequest request, @AuthenticationPrincipal Jwt jwt) {
        return moderation.ban(request, jwt);
    }

    @DeleteMapping("/bans/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void lift(@PathVariable Long userId, @AuthenticationPrincipal Jwt jwt) {
        moderation.lift(userId, jwt);
    }
}
