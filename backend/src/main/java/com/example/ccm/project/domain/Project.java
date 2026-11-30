package com.example.ccm.project.domain;

import com.example.ccm.shared.web.AuditedEntity;
import com.example.ccm.shared.web.BusinessRuleException;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "project")
public class Project extends AuditedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, updatable = false)
    private String code;
    @Column(nullable = false)
    private String name;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProjectStatus status = ProjectStatus.PLANNING;
    @Column(name = "owner_org_unit_id")
    private Long ownerOrgUnitId;
    @Column(name = "start_date")
    private LocalDate startDate;
    @Column(name = "end_date")
    private LocalDate endDate;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal budget;

    protected Project() {}

    public Project(String code, String name, Long ownerOrgUnitId, LocalDate startDate, LocalDate endDate, BigDecimal budget) {
        this.code = code;
        applyDetails(name, ownerOrgUnitId, startDate, endDate, budget);
    }

    public void update(String name, Long ownerOrgUnitId, LocalDate startDate, LocalDate endDate, BigDecimal budget) {
        if (status == ProjectStatus.COMPLETED || status == ProjectStatus.CANCELLED) {
            throw new BusinessRuleException("A " + status + " project cannot be modified");
        }
        applyDetails(name, ownerOrgUnitId, startDate, endDate, budget);
    }

    public void changeStatus(ProjectStatus target) {
        if (!status.canTransitionTo(target)) {
            throw new BusinessRuleException("Cannot change project status from " + status + " to " + target);
        }
        this.status = target;
    }

    private void applyDetails(String name, Long ownerOrgUnitId, LocalDate startDate, LocalDate endDate, BigDecimal budget) {
        if (budget == null || budget.signum() < 0) throw new BusinessRuleException("Budget must not be negative");
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new BusinessRuleException("End date must not be before start date");
        }
        this.name = name;
        this.ownerOrgUnitId = ownerOrgUnitId;
        this.startDate = startDate;
        this.endDate = endDate;
        this.budget = budget;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public ProjectStatus getStatus() { return status; }
    public Long getOwnerOrgUnitId() { return ownerOrgUnitId; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public BigDecimal getBudget() { return budget; }
}
