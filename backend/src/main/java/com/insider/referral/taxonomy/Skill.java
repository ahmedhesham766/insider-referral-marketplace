package com.insider.referral.taxonomy;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** A free tag (Java, SolidWorks, IFRS, ...). {@code key} is lower-case and single-spaced, so "Java" = "java". */
@Entity
@Table(name = "skills")
@Getter @Setter @NoArgsConstructor
public class Skill {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String key;
    private String name;
}
