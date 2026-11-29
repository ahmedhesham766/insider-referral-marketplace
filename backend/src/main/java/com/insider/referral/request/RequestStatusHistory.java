package com.insider.referral.request;

import java.time.Instant;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "request_status_history")
@Getter @Setter @NoArgsConstructor
public class RequestStatusHistory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long requestId;
    @Enumerated(EnumType.STRING)
    private RequestStatus fromStatus;
    @Enumerated(EnumType.STRING)
    private RequestStatus toStatus;
    private Long actorId;
    @Enumerated(EnumType.STRING)
    private ActorType actorType;
    private String reasonCode;
    private String reasonText;
    private Instant createdAt;
}
