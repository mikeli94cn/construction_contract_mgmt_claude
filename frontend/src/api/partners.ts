export type PartnerType = 'CONTRACTOR' | 'SUPPLIER' | 'CONSULTANT' | 'OTHER'
export type PartnerStatus = 'ACTIVE' | 'INACTIVE' | 'BLACKLISTED'

export interface Partner {
  id: number
  code: string
  name: string
  type: PartnerType
  status: PartnerStatus
  taxNo: string | null
  contactName: string | null
  phone: string | null
  email: string | null
  address: string | null
  version: number
}

export interface BankAccount {
  id: number
  bankName: string
  accountNo: string
  accountName: string
}

export const PARTNER_TYPES: PartnerType[] = ['CONTRACTOR', 'SUPPLIER', 'CONSULTANT', 'OTHER']
export const PARTNER_STATUSES: PartnerStatus[] = ['ACTIVE', 'INACTIVE', 'BLACKLISTED']

// UI hints only; the server enforces these rules.
export const canWritePartners = (roles: string[]) => roles.some((r) => ['ADMIN', 'CONTRACT_MANAGER'].includes(r))
export const canViewBankAccounts = (roles: string[]) =>
  roles.some((r) => ['ADMIN', 'CONTRACT_MANAGER', 'FINANCE'].includes(r))
export const canChangeStatus = (roles: string[], from: PartnerStatus, to: PartnerStatus) =>
  canWritePartners(roles) &&
  from !== to &&
  (!(from === 'BLACKLISTED' || to === 'BLACKLISTED') || roles.includes('ADMIN'))
