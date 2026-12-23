import type { PresurgicalForm } from '../entities/presurgical-form'

export type PresurgicalFormListFilter = 'all' | 'pending_review' | 'reviewed'

export interface PresurgicalFormListPageQuery {
  organizationId: string
  search: string
  filter: PresurgicalFormListFilter
  page: number
  pageSize: number
}

export interface PresurgicalFormListPageResult {
  items: PresurgicalForm[]
  total: number
  allTotal: number
  page: number
  pageSize: number
  totalPages: number
}

export interface PresurgicalFormRepository {
  create(form: PresurgicalForm): Promise<PresurgicalForm>
  listPage(query: PresurgicalFormListPageQuery): Promise<PresurgicalFormListPageResult>
  findById(id: string, organizationId: string): Promise<PresurgicalForm | null>
  update(form: PresurgicalForm): Promise<PresurgicalForm>
}
