package com.insider.referral.chat;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    List<ChatMessage> findByRequestIdOrderByCreatedAtAscIdAsc(Long requestId);

    @Query("select m from ChatMessage m where m.requestId = :requestId and m.id > :afterId order by m.id")
    List<ChatMessage> findAfter(Long requestId, Long afterId);
}
