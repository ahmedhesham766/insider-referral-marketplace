package com.insider.referral.file;

import java.time.Instant;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "files")
@Getter @Setter @NoArgsConstructor
public class StoredFile {
    public enum Purpose { CV, PHOTO, PROOF, CHAT_ATTACHMENT, REPORT_ATTACHMENT }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long ownerId;
    private String storageKey;
    @Enumerated(EnumType.STRING)
    private Purpose purpose;
    private String originalName;
    private String mime;
    private long size;
    private Instant createdAt;
}
