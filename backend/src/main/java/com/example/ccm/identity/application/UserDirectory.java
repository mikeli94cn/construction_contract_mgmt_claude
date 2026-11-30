package com.example.ccm.identity.application;

import com.example.ccm.identity.infrastructure.AppUserRepository;
import com.example.ccm.identity.infrastructure.OrgUnitRepository;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read-only lookups other modules may use instead of touching identity repositories. */
@Service
@Transactional(readOnly = true)
public class UserDirectory {
    private final AppUserRepository users;
    private final OrgUnitRepository orgUnits;

    public UserDirectory(AppUserRepository users, OrgUnitRepository orgUnits) {
        this.users = users;
        this.orgUnits = orgUnits;
    }

    public record Entry(Long id, String username, String fullName) {}

    /** Enabled users, for pickers (e.g. adding project members). Exposes no sensitive fields. */
    public java.util.List<Entry> listActive() {
        return users.findAll().stream().filter(u -> u.isEnabled())
            .map(u -> new Entry(u.getId(), u.getUsername(), u.getFullName())).toList();
    }

    public boolean activeUserExists(Long userId) {
        return users.findById(userId).map(u -> u.isEnabled()).orElse(false);
    }

    public boolean orgUnitExists(Long orgUnitId) {
        return orgUnits.existsById(orgUnitId);
    }

    public Map<Long, String> fullNames(Collection<Long> userIds) {
        Map<Long, String> names = new HashMap<>();
        users.findAllById(userIds).forEach(u -> names.put(u.getId(), u.getFullName()));
        return names;
    }
}
