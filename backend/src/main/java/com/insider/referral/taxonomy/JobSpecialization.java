package com.insider.referral.taxonomy;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** A specialization inside a field: Mechanical Engineering, Accounting, Backend Development, ... */
@Entity
@Table(name = "job_specializations")
@Getter @Setter @NoArgsConstructor
public class JobSpecialization {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long fieldId;
    private String code;
    private String name;
    private int sort;
    private boolean active = true;
}
