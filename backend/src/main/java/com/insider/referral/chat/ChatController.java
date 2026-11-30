package com.insider.referral.chat;

import java.security.Principal;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import com.insider.referral.request.ReferralRequestService.Actor;
import com.insider.referral.security.AuthPrincipal;
import com.insider.referral.user.Role;

@RestController
@RequestMapping("/api/v1")
public class ChatController {
    private final ChatService chat;

    public ChatController(ChatService chat) { this.chat = chat; }

    static Actor actor(AuthPrincipal p) { return actor(p.id(), p.role()); }

    static Actor actor(Long userId, Role role) {
        return switch (role) {
            case CANDIDATE -> Actor.candidate(userId);
            case REFERRER -> Actor.referrer(userId);
            case ADMIN -> Actor.admin(userId);
        };
    }

    /** {@code afterId} lets clients fetch only what they missed (e.g. after a WebSocket reconnect). */
    @GetMapping("/requests/{id}/chat")
    public List<ChatService.ChatMessageDto> list(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id,
                                                 @RequestParam(required = false) Long afterId) {
        return chat.list(actor(me), id, afterId);
    }

    @PostMapping("/requests/{id}/chat")
    @ResponseStatus(HttpStatus.CREATED)
    public ChatService.ChatMessageDto send(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id,
                                           @RequestBody ChatService.SendMessage body) {
        return chat.send(actor(me), id, body);
    }

    @PatchMapping("/requests/{id}/chat/{messageId}")
    public ChatService.ChatMessageDto edit(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id,
                                           @PathVariable Long messageId, @RequestBody ChatService.EditMessage body) {
        return chat.edit(actor(me), id, messageId, body);
    }

    @DeleteMapping("/requests/{id}/chat/{messageId}")
    public ChatService.ChatMessageDto delete(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id,
                                             @PathVariable Long messageId) {
        return chat.delete(actor(me), id, messageId);
    }

    /** "I've read up to here" (or to the end when no id is given). */
    @PostMapping("/requests/{id}/chat/read")
    public ChatService.ReadReceipt read(@AuthenticationPrincipal AuthPrincipal me, @PathVariable Long id,
                                        @RequestBody(required = false) ChatService.MarkRead body) {
        return chat.markRead(actor(me), id, body == null ? null : body.lastMessageId());
    }

    /** The inbox: conversations on the side the caller acts as, newest first. */
    @GetMapping("/chats")
    public List<ChatService.ChatSummary> inbox(@AuthenticationPrincipal AuthPrincipal me) {
        return chat.inbox(actor(me));
    }

    @GetMapping("/chats/unread-count")
    public Map<String, Long> unread(@AuthenticationPrincipal AuthPrincipal me) {
        return Map.of("count", chat.unreadTotal(actor(me)));
    }

    /** STOMP: clients SEND to /app/chat/{id}/typing while writing; the other party gets /user/queue/chat-typing. */
    @Controller
    static class TypingController {
        private final ChatService chat;

        TypingController(ChatService chat) { this.chat = chat; }

        @MessageMapping("/chat/{requestId}/typing")
        public void typing(@DestinationVariable Long requestId, Principal principal) {
            if (!(principal instanceof AbstractAuthenticationToken auth) || auth.getAuthorities().isEmpty()) return;
            String authority = auth.getAuthorities().iterator().next().getAuthority();
            Role role;
            try {
                role = Role.valueOf(authority.replaceFirst("^ROLE_", ""));
                chat.typing(actor(Long.valueOf(auth.getName()), role), requestId);
            } catch (IllegalArgumentException ignored) {
                // malformed principal: nothing to do for a typing hint
            }
        }
    }
}
