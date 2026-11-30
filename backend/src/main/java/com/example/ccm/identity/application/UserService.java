package com.example.ccm.identity.application;

import com.example.ccm.identity.domain.AppUser;
import com.example.ccm.identity.domain.OrgUnit;
import com.example.ccm.identity.domain.Role;
import com.example.ccm.identity.infrastructure.AppUserRepository;
import com.example.ccm.identity.infrastructure.OrgUnitRepository;
import com.example.ccm.identity.infrastructure.RoleRepository;
import com.example.ccm.shared.web.BusinessRuleException;
import com.example.ccm.shared.web.NotFoundException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UserService {
    private final AppUserRepository users;
    private final RoleRepository roles;
    private final OrgUnitRepository orgUnits;
    private final PasswordEncoder encoder;

    public UserService(AppUserRepository users, RoleRepository roles, OrgUnitRepository orgUnits, PasswordEncoder encoder) {
        this.users = users;
        this.roles = roles;
        this.orgUnits = orgUnits;
        this.encoder = encoder;
    }

    @Transactional(readOnly = true)
    public Page<AppUser> list(Pageable pageable) { return users.findAll(pageable); }

    @Transactional(readOnly = true)
    public AppUser get(Long id) {
        return users.findById(id).orElseThrow(() -> new NotFoundException("User not found: " + id));
    }

    public AppUser create(String username, String password, String fullName, String email, Long orgUnitId, Set<String> roleCodes) {
        if (users.existsByUsername(username)) throw new BusinessRuleException("Username already exists");
        checkOrg(orgUnitId);
        AppUser u = new AppUser(username, encoder.encode(password), fullName, email, orgUnitId);
        u.replaceRoles(resolveRoles(roleCodes));
        return users.save(u);
    }

    public AppUser update(Long id, String fullName, String email, Long orgUnitId, boolean enabled, Set<String> roleCodes, String newPassword) {
        AppUser u = get(id);
        checkOrg(orgUnitId);
        u.updateProfile(fullName, email, orgUnitId, enabled);
        if (roleCodes != null) u.replaceRoles(resolveRoles(roleCodes));
        if (newPassword != null && !newPassword.isBlank()) u.changePassword(encoder.encode(newPassword));
        return users.saveAndFlush(u);
    }

    public OrgUnit createOrgUnit(String code, String name, Long parentId) {
        checkOrg(parentId);
        return orgUnits.save(new OrgUnit(code, name, parentId));
    }

    @Transactional(readOnly = true)
    public List<OrgUnit> listOrgUnits() { return orgUnits.findAll(); }

    private void checkOrg(Long orgUnitId) {
        if (orgUnitId != null && !orgUnits.existsById(orgUnitId)) {
            throw new BusinessRuleException("Org unit does not exist: " + orgUnitId);
        }
    }

    private Set<Role> resolveRoles(Set<String> codes) {
        if (codes == null || codes.isEmpty()) return new HashSet<>();
        List<Role> found = roles.findByCodeIn(codes);
        if (found.size() != codes.size()) throw new BusinessRuleException("Unknown role in: " + codes);
        return new HashSet<>(found);
    }
}
