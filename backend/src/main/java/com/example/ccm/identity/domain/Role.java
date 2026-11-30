package com.example.ccm.identity.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "role")
public class Role {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private String code;

    protected Role() {}

    public Long getId() { return id; }
    public String getCode() { return code; }
}
