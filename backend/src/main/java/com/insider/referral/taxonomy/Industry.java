package com.insider.referral.taxonomy;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** What the employer does: Automotive, Banking, Telecommunications, ... */
@Entity
@Table(name = "industries")
@Getter @Setter @NoArgsConstructor
public class Industry {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String code;
    private String name;
    private int sort;
    private boolean active = true;
}
