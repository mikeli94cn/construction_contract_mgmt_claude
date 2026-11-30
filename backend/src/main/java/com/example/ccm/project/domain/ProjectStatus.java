package com.example.ccm.project.domain;

public enum ProjectStatus {
    PLANNING, ACTIVE, ON_HOLD, COMPLETED, CANCELLED;

    public boolean canTransitionTo(ProjectStatus target) {
        return switch (this) {
            case PLANNING -> target == ACTIVE || target == CANCELLED;
            case ACTIVE -> target == ON_HOLD || target == COMPLETED || target == CANCELLED;
            case ON_HOLD -> target == ACTIVE || target == CANCELLED;
            case COMPLETED, CANCELLED -> false;
        };
    }
}
