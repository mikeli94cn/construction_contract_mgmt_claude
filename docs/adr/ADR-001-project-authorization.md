# ADR-001: Project-level (resource) authorization

**Status:** Accepted

## Context
Global roles (ADMIN, PROJECT_MANAGER, ...) are not enough: users must only see and change projects they belong to, and every later module (contracts, payments, ...) is scoped to a project.

## Decision
- `project_member(project_id, user_id, project_role)` with project roles MANAGER, MEMBER, VIEWER.
- `ProjectAccessPolicy` (project.application) is the single place that decides access:
  - `requireView`: ADMIN or any member.
  - `requireWrite`: ADMIN, MANAGER or MEMBER.
  - `requireManage` (edit project, status, membership): ADMIN or MANAGER.
- Global role gates only *creation* (ADMIN or PROJECT_MANAGER); the creator becomes the project's MANAGER.
- Lists are filtered in the query (`findAccessibleTo`), not after loading.
- Other modules call the policy with the project id; they never read `project_member` directly.
- A project always keeps at least one MANAGER.
- Updates carry the entity `version`; a stale version yields HTTP 409. COMPLETED/CANCELLED projects are immutable.
- Other modules read user data through `UserDirectory`, not identity repositories.

## Consequences
Non-members get 403 on project resources (existence of a project id is not hidden). Contract/payment slices must call `requireView`/`requireWrite` for their project.
