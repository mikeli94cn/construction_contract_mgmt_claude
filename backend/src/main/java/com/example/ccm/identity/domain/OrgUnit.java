package com.example.ccm.identity.domain;

import com.example.ccm.shared.web.AuditedEntity;
import jakarta.persistence.*;

@Entity
@Table(name = "org_unit")
public class OrgUnit extends AuditedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "parent_id")
    private Long parentId;
    @Column(nullable = false, unique = true)
    private String code;
    @Column(nullable = false)
    private String name;

    protected OrgUnit() {}

    public OrgUnit(String code, String name, Long parentId) {
        this.code = code;
        this.name = name;
        this.parentId = parentId;
    }

    public Long getId() { return id; }
    public Long getParentId() { return parentId; }
    public String getCode() { return code; }
    public String getName() { return name; }
}
