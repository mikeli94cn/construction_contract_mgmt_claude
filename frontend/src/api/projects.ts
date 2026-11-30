export type ProjectStatus = 'PLANNING' | 'ACTIVE' | 'ON_HOLD' | 'COMPLETED' | 'CANCELLED'
export type ProjectRole = 'MANAGER' | 'MEMBER' | 'VIEWER'

export interface Project {
  id: number
  code: string
  name: string
  status: ProjectStatus
  ownerOrgUnitId: number | null
  startDate: string | null
  endDate: string | null
  budget: number
  version: number
}

export interface Member {
  userId: number
  fullName: string
  projectRole: ProjectRole
}

export const PROJECT_ROLES: ProjectRole[] = ['MANAGER', 'MEMBER', 'VIEWER']

// Mirrors the server-side state machine; the server remains authoritative.
export const NEXT_STATUSES: Record<ProjectStatus, ProjectStatus[]> = {
  PLANNING: ['ACTIVE', 'CANCELLED'],
  ACTIVE: ['ON_HOLD', 'COMPLETED', 'CANCELLED'],
  ON_HOLD: ['ACTIVE', 'CANCELLED'],
  COMPLETED: [],
  CANCELLED: []
}
