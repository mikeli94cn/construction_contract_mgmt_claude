package com.example.ccm.identity.domain;

import com.example.ccm.shared.web.AuditedEntity;
import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "app_user")
public class AppUser extends AuditedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private String username;
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;
    @Column(name = "full_name", nullable = false)
    private String fullName;
    private String email;
    @Column(name = "org_unit_id")
    private Long orgUnitId;
    private boolean enabled = true;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "user_role", joinColumns = @JoinColumn(name = "user_id"),
        inverseJoinColumns = @JoinColumn(name = "role_id"))
    private Set<Role> roles = new HashSet<>();

    protected AppUser() {}

    public AppUser(String username, String passwordHash, String fullName, String email, Long orgUnitId) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.email = email;
        this.orgUnitId = orgUnitId;
    }

    public void updateProfile(String fullName, String email, Long orgUnitId, boolean enabled) {
        this.fullName = fullName;
        this.email = email;
        this.orgUnitId = orgUnitId;
        this.enabled = enabled;
    }

    public void changePassword(String hash) { this.passwordHash = hash; }
    public void replaceRoles(Set<Role> newRoles) { this.roles = new HashSet<>(newRoles); }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public Long getOrgUnitId() { return orgUnitId; }
    public boolean isEnabled() { return enabled; }
    public Set<Role> getRoles() { return roles; }
}
