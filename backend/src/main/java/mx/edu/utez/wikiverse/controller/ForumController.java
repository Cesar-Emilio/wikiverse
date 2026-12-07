package mx.edu.utez.wikiverse.controller;

import mx.edu.utez.wikiverse.service.ForumService;

import jakarta.validation.Valid;
import mx.edu.utez.wikiverse.dto.ForumDtos.CreatedThread;
import mx.edu.utez.wikiverse.dto.ForumDtos.ForumOverview;
import mx.edu.utez.wikiverse.dto.ForumDtos.LikeState;
import mx.edu.utez.wikiverse.dto.ForumDtos.MessageRequest;
import mx.edu.utez.wikiverse.dto.ForumDtos.MessageView;
import mx.edu.utez.wikiverse.dto.ForumDtos.ThreadDetail;
import mx.edu.utez.wikiverse.dto.ForumDtos.ThreadRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/forum")
public class ForumController {

    private final ForumService forum;

    public ForumController(ForumService forum) {
        this.forum = forum;
    }

    @GetMapping("/threads")
    public ForumOverview threads(@RequestParam(required = false) Long gameId, @AuthenticationPrincipal Jwt jwt) {
        return forum.overview(gameId, jwt);
    }

    @PostMapping("/threads")
    @ResponseStatus(HttpStatus.CREATED)
    public CreatedThread create(@Valid @RequestBody ThreadRequest request, @AuthenticationPrincipal Jwt jwt) {
        return forum.create(request, jwt);
    }

    @GetMapping("/threads/{id}")
    public ThreadDetail thread(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return forum.detail(id, jwt);
    }

    @PostMapping("/threads/{id}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public MessageView reply(@PathVariable Long id, @Valid @RequestBody MessageRequest request,
                             @AuthenticationPrincipal Jwt jwt) {
        return forum.reply(id, request, jwt);
    }

    @DeleteMapping("/threads/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteThread(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        forum.deleteThread(id, jwt);
    }

    @DeleteMapping("/messages/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMessage(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        forum.deleteMessage(id, jwt);
    }

    @PutMapping("/messages/{id}/like")
    public LikeState like(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return forum.like(id, true, jwt);
    }

    @DeleteMapping("/messages/{id}/like")
    public LikeState unlike(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return forum.like(id, false, jwt);
    }
}
