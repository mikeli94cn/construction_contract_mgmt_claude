package com.example.ccm.identity.api;

import com.example.ccm.identity.application.UserService;
import com.example.ccm.identity.domain.AppUser;
import com.example.ccm.identity.domain.OrgUnit;
import com.example.ccm.identity.domain.Role;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {
    public record UserResponse(Long id, String username, String fullName, String email, Long orgUnitId,
                               boolean enabled, List<String> roles, long version) {
        static UserResponse of(AppUser u) {
            return new UserResponse(u.getId(), u.getUsername(), u.getFullName(), u.getEmail(), u.getOrgUnitId(),
                u.isEnabled(), u.getRoles().stream().map(Role::getCode).sorted().toList(), u.getVersion());
        }
    }
    public record CreateUserRequest(@NotBlank @Size(max = 100) String username,
                                    @NotBlank @Size(min = 8, max = 72) String password,
                                    @NotBlank @Size(max = 200) String fullName,
                                    @Size(max = 200) String email, Long orgUnitId, Set<String> roles) {}
    public record UpdateUserRequest(@NotBlank @Size(max = 200) String fullName, @Size(max = 200) String email,
                                    Long orgUnitId, boolean enabled, Set<String> roles,
                                    @Size(min = 8, max = 72) String newPassword) {}
    public record OrgUnitRequest(@NotBlank @Size(max = 50) String code, @NotBlank @Size(max = 200) String name, Long parentId) {}
    public record OrgUnitResponse(Long id, String code, String name, Long parentId) {
        static OrgUnitResponse of(OrgUnit o) { return new OrgUnitResponse(o.getId(), o.getCode(), o.getName(), o.getParentId()); }
    }

    private final UserService service;

    public UserController(UserService service) { this.service = service; }

    @GetMapping("/users")
    Page<UserResponse> list(Pageable pageable) { return service.list(pageable).map(UserResponse::of); }

    @GetMapping("/users/{id}")
    UserResponse get(@PathVariable Long id) { return UserResponse.of(service.get(id)); }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    UserResponse create(@Valid @RequestBody CreateUserRequest r) {
        return UserResponse.of(service.create(r.username(), r.password(), r.fullName(), r.email(), r.orgUnitId(), r.roles()));
    }

    @PutMapping("/users/{id}")
    UserResponse update(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest r) {
        return UserResponse.of(service.update(id, r.fullName(), r.email(), r.orgUnitId(), r.enabled(), r.roles(), r.newPassword()));
    }

    @GetMapping("/org-units")
    List<OrgUnitResponse> orgUnits() { return service.listOrgUnits().stream().map(OrgUnitResponse::of).toList(); }

    @PostMapping("/org-units")
    @ResponseStatus(HttpStatus.CREATED)
    OrgUnitResponse createOrgUnit(@Valid @RequestBody OrgUnitRequest r) {
        return OrgUnitResponse.of(service.createOrgUnit(r.code(), r.name(), r.parentId()));
    }
}
