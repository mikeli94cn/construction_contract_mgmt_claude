export interface GuardMeta {
  public?: boolean
  roles?: string[]
}

// Returns a redirect path, or null to allow navigation.
export function resolveGuard(
  meta: GuardMeta,
  isAuthenticated: boolean,
  userRoles: string[]
): string | null {
  if (meta.public) return null
  if (!isAuthenticated) return '/login'
  if (meta.roles && !meta.roles.some((r) => userRoles.includes(r))) return '/'
  return null
}
