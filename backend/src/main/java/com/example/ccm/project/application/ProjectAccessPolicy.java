package com.example.ccm.project.application;

import com.example.ccm.project.domain.ProjectMember;
import com.example.ccm.project.domain.ProjectRole;
import com.example.ccm.project.infrastructure.ProjectMemberRepository;
import com.example.ccm.shared.security.CurrentUser;
import com.example.ccm.shared.web.NotFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Resource-level authorization for projects. Other modules (contracts, payments, ...)
 * must call this before exposing anything scoped to a project.
 */
@Component
@Transactional(readOnly = true)
public class ProjectAccessPolicy {
    private final ProjectMemberRepository members;

    public ProjectAccessPolicy(ProjectMemberRepository members) {
        this.members = members;
    }

    public boolean isAdmin() {
        return CurrentUser.hasRole("ADMIN");
    }

    public void requireView(Long projectId) {
        if (isAdmin()) return;
        if (!members.existsByProjectIdAndUserId(projectId, CurrentUser.id())) {
            throw new AccessDeniedException("Not a member of project " + projectId);
        }
    }

    /** Edit project-scoped data: admin, or a MANAGER / MEMBER of the project. */
    public void requireWrite(Long projectId) {
        if (isAdmin()) return;
        ProjectRole role = roleOf(projectId);
        if (role != ProjectRole.MANAGER && role != ProjectRole.MEMBER) {
            throw new AccessDeniedException("Write access denied for project " + projectId);
        }
    }

    /** Manage the project itself and its membership: admin or project MANAGER. */
    public void requireManage(Long projectId) {
        if (isAdmin()) return;
        if (roleOf(projectId) != ProjectRole.MANAGER) {
            throw new AccessDeniedException("Manager access required for project " + projectId);
        }
    }

    private ProjectRole roleOf(Long projectId) {
        return members.findByProjectIdAndUserId(projectId, CurrentUser.id())
            .map(ProjectMember::getProjectRole).orElse(null);
    }

    public static NotFoundException notFound(Long id) {
        return new NotFoundException("Project not found: " + id);
    }
}
