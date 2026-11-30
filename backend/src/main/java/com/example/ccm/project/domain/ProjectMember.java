package com.example.ccm.project.domain;

import jakarta.persistence.*;
import java.io.Serializable;

@Entity
@Table(name = "project_member")
@IdClass(ProjectMember.Key.class)
public class ProjectMember {
    public record Key(Long projectId, Long userId) implements Serializable {}

    @Id
    @Column(name = "project_id")
    private Long projectId;
    @Id
    @Column(name = "user_id")
    private Long userId;
    @Enumerated(EnumType.STRING)
    @Column(name = "project_role", nullable = false)
    private ProjectRole projectRole;

    protected ProjectMember() {}

    public ProjectMember(Long projectId, Long userId, ProjectRole projectRole) {
        this.projectId = projectId;
        this.userId = userId;
        this.projectRole = projectRole;
    }

    public void changeRole(ProjectRole role) { this.projectRole = role; }

    public Long getProjectId() { return projectId; }
    public Long getUserId() { return userId; }
    public ProjectRole getProjectRole() { return projectRole; }
}
