package com.insider.referral.taxonomy;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** A broad professional field: Engineering, Finance & Accounting, Software & IT, ... */
@Entity
@Table(name = "job_fields")
@Getter @Setter @NoArgsConstructor
public class JobField {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String code;
    private String name;
    private int sort;
    private boolean active = true;
}
