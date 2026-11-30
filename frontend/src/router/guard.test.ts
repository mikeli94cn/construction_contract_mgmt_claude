import { describe, expect, it } from 'vitest'
import { resolveGuard } from './guard'

describe('resolveGuard', () => {
  it('allows public routes', () => {
    expect(resolveGuard({ public: true }, false, [])).toBeNull()
  })
  it('redirects anonymous users to login', () => {
    expect(resolveGuard({}, false, [])).toBe('/login')
  })
  it('redirects users lacking the required role', () => {
    expect(resolveGuard({ roles: ['ADMIN'] }, true, ['VIEWER'])).toBe('/')
  })
  it('allows users with the required role', () => {
    expect(resolveGuard({ roles: ['ADMIN'] }, true, ['ADMIN'])).toBeNull()
  })
})
