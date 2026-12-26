import { describe, expect, it, vi } from 'vitest'
import { createPreEvaluationFormDetailViewModel } from './pre-evaluation-form-detail-view-model'
import type { PreEvaluationFormDetailViewModelDependencies } from './pre-evaluation-form-detail-view-model.module'

const ALREADY_LINKED = 'Este formulario ya está vinculado a un paciente.'

// What $fetch throws over HTTP/2: the status line carries no text.
const serverError = { statusCode: 400, statusMessage: '', data: { message: ALREADY_LINKED } }

const makeViewModel = () => {
  const getDetail = vi
    .fn()
    .mockResolvedValueOnce({ id: 'form_1', patientId: null })
    .mockResolvedValue({ id: 'form_1', patientId: 'patient_1' })
  const reject = vi.fn().mockRejectedValue(serverError)

  const viewModel = createPreEvaluationFormDetailViewModel({
    formId: 'form_1',
    getPreEvaluationFormDetailUseCase: { execute: getDetail },
    createPatientFromPreEvaluationFormUseCase: { execute: reject },
    linkPreEvaluationFormToPatientUseCase: { execute: reject },
    getPatientDetailUseCase: { execute: vi.fn().mockResolvedValue({ id: 'patient_1' }) },
    listPatientsUseCase: { execute: vi.fn() },
  } as unknown as PreEvaluationFormDetailViewModelDependencies)

  return viewModel
}

describe('pre-evaluation form detail view model', () => {
  it('shows the server message and the current link when creating the patient fails', async () => {
    const viewModel = makeViewModel()
    await viewModel.loadForm()

    await viewModel.confirmCreatePatient()

    expect(viewModel.actionErrorMessage.value).toBe(ALREADY_LINKED)
    expect(viewModel.linkedPatient.value?.id).toBe('patient_1')
    expect(viewModel.actionPending.value).toBe(false)
  })

  it('shows the server message and the current link when linking fails', async () => {
    const viewModel = makeViewModel()
    await viewModel.loadForm()

    await viewModel.linkToPatient('patient_2')

    expect(viewModel.actionErrorMessage.value).toBe(ALREADY_LINKED)
    expect(viewModel.linkedPatient.value?.id).toBe('patient_1')
  })
})
