package com.example.ccm.identity.infrastructure;

import com.example.ccm.identity.domain.OrgUnit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrgUnitRepository extends JpaRepository<OrgUnit, Long> {
}
