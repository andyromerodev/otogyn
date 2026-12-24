export interface ProfessionalDirectory {
  /** True when the user is an active member of the organization. */
  isActiveMember(organizationId: string, userId: string): Promise<boolean>
}
