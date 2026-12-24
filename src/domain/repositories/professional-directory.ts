export interface ProfessionalDirectory {
  /** True when the user belongs to the organization, active or not. */
  isMember(organizationId: string, userId: string): Promise<boolean>
}
