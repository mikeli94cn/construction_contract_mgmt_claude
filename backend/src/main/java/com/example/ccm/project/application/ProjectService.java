package com.example.ccm.project.application;

import com.example.ccm.identity.application.UserDirectory;
import com.example.ccm.project.domain.Project;
import com.example.ccm.project.domain.ProjectMember;
import com.example.ccm.project.domain.ProjectRole;
import com.example.ccm.project.domain.ProjectStatus;
import com.example.ccm.project.infrastructure.ProjectMemberRepository;
import com.example.ccm.project.infrastructure.ProjectRepository;
import com.example.ccm.shared.security.CurrentUser;
import com.example.ccm.shared.web.BusinessRuleException;
import com.example.ccm.shared.web.NotFoundException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ProjectService {
    public record Details(String name, Long ownerOrgUnitId, LocalDate startDate, LocalDate endDate, BigDecimal budget) {}

    private final ProjectRepository projects;
    private final ProjectMemberRepository members;
    private final ProjectAccessPolicy policy;
    private final UserDirectory directory;

    public ProjectService(ProjectRepository projects, ProjectMemberRepository members,
                          ProjectAccessPolicy policy, UserDirectory directory) {
        this.projects = projects;
        this.members = members;
        this.policy = policy;
        this.directory = directory;
    }

    public Project create(String code, Details d) {
        if (projects.existsByCode(code)) throw new BusinessRuleException("Project code already exists: " + code);
        checkOrg(d.ownerOrgUnitId());
        Project p = projects.save(new Project(code, d.name(), d.ownerOrgUnitId(), d.startDate(), d.endDate(), d.budget()));
        members.save(new ProjectMember(p.getId(), CurrentUser.id(), ProjectRole.MANAGER));
        return p;
    }

    @Transactional(readOnly = true)
    public Page<Project> list(Pageable pageable) {
        return policy.isAdmin() ? projects.findAll(pageable) : projects.findAccessibleTo(CurrentUser.id(), pageable);
    }

    @Transactional(readOnly = true)
    public Project get(Long id) {
        Project p = load(id);
        policy.requireView(id);
        return p;
    }

    public Project update(Long id, long expectedVersion, Details d) {
        Project p = load(id);
        policy.requireManage(id);
        checkVersion(p, expectedVersion);
        checkOrg(d.ownerOrgUnitId());
        p.update(d.name(), d.ownerOrgUnitId(), d.startDate(), d.endDate(), d.budget());
        return projects.saveAndFlush(p);
    }

    public Project changeStatus(Long id, long expectedVersion, ProjectStatus target) {
        Project p = load(id);
        policy.requireManage(id);
        checkVersion(p, expectedVersion);
        p.changeStatus(target);
        return projects.saveAndFlush(p);
    }

    @Transactional(readOnly = true)
    public List<ProjectMember> listMembers(Long projectId) {
        load(projectId);
        policy.requireView(projectId);
        return members.findByProjectId(projectId);
    }

    public ProjectMember addOrUpdateMember(Long projectId, Long userId, ProjectRole role) {
        load(projectId);
        policy.requireManage(projectId);
        if (!directory.activeUserExists(userId)) throw new BusinessRuleException("User does not exist or is disabled: " + userId);
        ProjectMember m = members.findByProjectIdAndUserId(projectId, userId).orElse(null);
        if (m == null) return members.save(new ProjectMember(projectId, userId, role));
        if (m.getProjectRole() == ProjectRole.MANAGER && role != ProjectRole.MANAGER) requireOtherManager(projectId);
        m.changeRole(role);
        return members.save(m);
    }

    public void removeMember(Long projectId, Long userId) {
        load(projectId);
        policy.requireManage(projectId);
        ProjectMember m = members.findByProjectIdAndUserId(projectId, userId)
            .orElseThrow(() -> new NotFoundException("Member not found: " + userId));
        if (m.getProjectRole() == ProjectRole.MANAGER) requireOtherManager(projectId);
        members.delete(m);
    }

    private void requireOtherManager(Long projectId) {
        if (members.countByProjectIdAndProjectRole(projectId, ProjectRole.MANAGER) <= 1) {
            throw new BusinessRuleException("A project must keep at least one manager");
        }
    }

    private Project load(Long id) {
        return projects.findById(id).orElseThrow(() -> ProjectAccessPolicy.notFound(id));
    }

    private void checkOrg(Long orgUnitId) {
        if (orgUnitId != null && !directory.orgUnitExists(orgUnitId)) {
            throw new BusinessRuleException("Org unit does not exist: " + orgUnitId);
        }
    }

    private void checkVersion(Project p, long expected) {
        if (p.getVersion() != expected) throw new ObjectOptimisticLockingFailureException(Project.class, p.getId());
    }
}
