import { and, eq } from 'drizzle-orm'
import type { ProfessionalDirectory } from '../../domain/repositories/professional-directory'
import type { DrizzleClient } from '../database/drizzle/client'
import { getDrizzleClient } from '../database/drizzle/client'
import { organizationMembers } from '../database/schema'

export class DrizzleProfessionalDirectory implements ProfessionalDirectory {
  constructor(private readonly db: DrizzleClient = getDrizzleClient()) {}

  async isActiveMember(organizationId: string, userId: string): Promise<boolean> {
    const rows = await this.db
      .select({ userId: organizationMembers.userId })
      .from(organizationMembers)
      .where(
        and(
          eq(organizationMembers.organizationId, organizationId),
          eq(organizationMembers.userId, userId),
          eq(organizationMembers.isActive, true),
        ),
      )
      .limit(1)

    return rows.length > 0
  }
}
