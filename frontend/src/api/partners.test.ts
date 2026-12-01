import { describe, expect, it } from 'vitest'
import { canChangeStatus, canViewBankAccounts, canWritePartners } from './partners'

describe('partner permissions', () => {
  it('limits writes to admin and contract manager', () => {
    expect(canWritePartners(['CONTRACT_MANAGER'])).toBe(true)
    expect(canWritePartners(['FINANCE', 'VIEWER'])).toBe(false)
  })
  it('lets finance see bank accounts but not viewers', () => {
    expect(canViewBankAccounts(['FINANCE'])).toBe(true)
    expect(canViewBankAccounts(['VIEWER'])).toBe(false)
  })
  it('reserves blacklist changes for admins', () => {
    expect(canChangeStatus(['CONTRACT_MANAGER'], 'ACTIVE', 'BLACKLISTED')).toBe(false)
    expect(canChangeStatus(['CONTRACT_MANAGER'], 'BLACKLISTED', 'ACTIVE')).toBe(false)
    expect(canChangeStatus(['ADMIN'], 'ACTIVE', 'BLACKLISTED')).toBe(true)
    expect(canChangeStatus(['CONTRACT_MANAGER'], 'ACTIVE', 'INACTIVE')).toBe(true)
    expect(canChangeStatus(['ADMIN'], 'ACTIVE', 'ACTIVE')).toBe(false)
  })
})
