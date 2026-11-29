package com.insider.referral.chat;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import com.insider.referral.request.ReferralRequestService.Actor;
import com.insider.referral.security.AuthPrincipal;

@RestController
@RequestMapping("/api/v1/requests/{id}/chat")
public class ChatController {
    private final ChatService chat;

    public ChatController(ChatService chat) { this.chat = chat; }

    static Actor actor(AuthPrincipal p) {
        return switch (p.role()) {
            case CANDIDATE -> Actor.candidate(p.id());
            case REFERRER -> Actor.referrer(p.id());
            case ADMIN -> Actor.admin(p.id());
        };
    }

    /** {@code afterId} lets clients fetch only what they missed (e.g. after a WebSocket reconnect). */
    @GetMapping
    public List<ChatService.ChatMessageDto> list(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id,
                                                 @RequestParam(required = false) Long afterId) {
        return chat.list(actor(me), id, afterId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ChatService.ChatMessageDto send(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id,
                                           @RequestBody ChatService.SendMessage body) {
        return chat.send(actor(me), id, body);
    }
}
