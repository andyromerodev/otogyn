import type {
  PresurgicalFormListFilter,
  PresurgicalFormListPageResult,
  PresurgicalFormRepository,
} from '../../../domain/repositories/presurgical-form-repository'

export class ListPresurgicalFormsUseCase {
  constructor(private readonly presurgicalFormRepository: PresurgicalFormRepository) {}

  execute(input: {
    organizationId: string
    search?: string
    filter?: PresurgicalFormListFilter
    page?: number
    pageSize?: number
  }): Promise<PresurgicalFormListPageResult> {
    return this.presurgicalFormRepository.listPage({
      organizationId: input.organizationId,
      search: input.search?.trim() ?? '',
      filter: input.filter ?? 'all',
      page: input.page ?? 1,
      pageSize: input.pageSize ?? 10,
    })
  }
}
