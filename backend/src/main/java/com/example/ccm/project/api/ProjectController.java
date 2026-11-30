package com.example.ccm.project.api;

import com.example.ccm.identity.application.UserDirectory;
import com.example.ccm.project.application.ProjectService;
import com.example.ccm.project.domain.Project;
import com.example.ccm.project.domain.ProjectMember;
import com.example.ccm.project.domain.ProjectRole;
import com.example.ccm.project.domain.ProjectStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/projects")
public class ProjectController {
    public record ProjectResponse(Long id, String code, String name, ProjectStatus status, Long ownerOrgUnitId,
                                  LocalDate startDate, LocalDate endDate, BigDecimal budget, long version) {
        static ProjectResponse of(Project p) {
            return new ProjectResponse(p.getId(), p.getCode(), p.getName(), p.getStatus(), p.getOwnerOrgUnitId(),
                p.getStartDate(), p.getEndDate(), p.getBudget(), p.getVersion());
        }
    }
    public record CreateProjectRequest(@NotBlank @Size(max = 50) String code,
                                       @NotBlank @Size(max = 200) String name,
                                       Long ownerOrgUnitId, LocalDate startDate, LocalDate endDate,
                                       @NotNull @DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal budget) {}
    public record UpdateProjectRequest(@NotBlank @Size(max = 200) String name,
                                       Long ownerOrgUnitId, LocalDate startDate, LocalDate endDate,
                                       @NotNull @DecimalMin("0.00") @Digits(integer = 17, fraction = 2) BigDecimal budget,
                                       @NotNull Long version) {}
    public record StatusRequest(@NotNull ProjectStatus status, @NotNull Long version) {}
    public record MemberRequest(@NotNull Long userId, @NotNull ProjectRole projectRole) {}
    public record MemberResponse(Long userId, String fullName, ProjectRole projectRole) {}

    private final ProjectService service;
    private final UserDirectory directory;

    public ProjectController(ProjectService service, UserDirectory directory) {
        this.service = service;
        this.directory = directory;
    }

    @GetMapping
    Page<ProjectResponse> list(Pageable pageable) { return service.list(pageable).map(ProjectResponse::of); }

    @GetMapping("/{id}")
    ProjectResponse get(@PathVariable Long id) { return ProjectResponse.of(service.get(id)); }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','PROJECT_MANAGER')")
    @ResponseStatus(HttpStatus.CREATED)
    ProjectResponse create(@Valid @RequestBody CreateProjectRequest r) {
        return ProjectResponse.of(service.create(r.code(),
            new ProjectService.Details(r.name(), r.ownerOrgUnitId(), r.startDate(), r.endDate(), r.budget())));
    }

    @PutMapping("/{id}")
    ProjectResponse update(@PathVariable Long id, @Valid @RequestBody UpdateProjectRequest r) {
        return ProjectResponse.of(service.update(id, r.version(),
            new ProjectService.Details(r.name(), r.ownerOrgUnitId(), r.startDate(), r.endDate(), r.budget())));
    }

    @PostMapping("/{id}/status")
    ProjectResponse changeStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest r) {
        return ProjectResponse.of(service.changeStatus(id, r.version(), r.status()));
    }

    @GetMapping("/{id}/members")
    List<MemberResponse> members(@PathVariable Long id) {
        return toResponses(service.listMembers(id));
    }

    @PutMapping("/{id}/members")
    MemberResponse addMember(@PathVariable Long id, @Valid @RequestBody MemberRequest r) {
        return toResponses(List.of(service.addOrUpdateMember(id, r.userId(), r.projectRole()))).get(0);
    }

    @DeleteMapping("/{id}/members/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removeMember(@PathVariable Long id, @PathVariable Long userId) { service.removeMember(id, userId); }

    private List<MemberResponse> toResponses(List<ProjectMember> ms) {
        Map<Long, String> names = directory.fullNames(ms.stream().map(ProjectMember::getUserId).toList());
        return ms.stream().map(m -> new MemberResponse(m.getUserId(), names.get(m.getUserId()), m.getProjectRole())).toList();
    }
}
