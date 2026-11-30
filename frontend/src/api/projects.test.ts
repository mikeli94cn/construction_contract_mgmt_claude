import { describe, expect, it } from 'vitest'
import { NEXT_STATUSES } from './projects'

describe('NEXT_STATUSES', () => {
  it('has no transitions out of terminal states', () => {
    expect(NEXT_STATUSES.COMPLETED).toEqual([])
    expect(NEXT_STATUSES.CANCELLED).toEqual([])
  })
  it('allows cancelling any non-terminal project', () => {
    for (const s of ['PLANNING', 'ACTIVE', 'ON_HOLD'] as const) {
      expect(NEXT_STATUSES[s]).toContain('CANCELLED')
    }
  })
})
