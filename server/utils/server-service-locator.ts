import { CancelAppointmentUseCase } from '../../src/application/use-cases/cancel-appointment'
import { GetAppointmentStatsUseCase } from '../../src/application/use-cases/get-appointment-stats'
import { GetCalendarDayUseCase } from '../../src/application/use-cases/calendar/get-calendar-day'
import { GetCalendarMonthUseCase } from '../../src/application/use-cases/calendar/get-calendar-month'
import { GetCalendarWeekUseCase } from '../../src/application/use-cases/calendar/get-calendar-week'
import { ChangeAppointmentStatusUseCase } from '../../src/application/use-cases/change-appointment-status'
import { CreateAvailabilityUseCase } from '../../src/application/use-cases/availability/create-availability'
import { CreateBlockedSlotUseCase } from '../../src/application/use-cases/availability/create-blocked-slot'
import { CreateAssistantUseCase } from '../../src/application/use-cases/create-assistant'
import { CreatePatientUseCase } from '../../src/application/use-cases/create-patient'
import { CreateServiceUseCase } from '../../src/application/use-cases/create-service'
import { DeactivateAssistantUseCase } from '../../src/application/use-cases/deactivate-assistant'
import { DeleteServiceUseCase } from '../../src/application/use-cases/delete-service'
import { DeleteAssistantUseCase } from '../../src/application/use-cases/delete-assistant'
import { DeleteBlockedSlotUseCase } from '../../src/application/use-cases/availability/delete-blocked-slot'
import { GetAppointmentAvailableSlotsUseCase } from '../../src/application/use-cases/get-appointment-available-slots'
import { GetAppointmentDetailUseCase } from '../../src/application/use-cases/get-appointment-detail'
import { GetDashboardSummaryUseCase } from '../../src/application/use-cases/get-dashboard-summary'
import { GetPatientDetailUseCase } from '../../src/application/use-cases/get-patient-detail'
import { GetServiceDetailUseCase } from '../../src/application/use-cases/get-service-detail'
import { GetTodayAppointmentsUseCase } from '../../src/application/use-cases/get-today-appointments'
import { ListAssistantsUseCase } from '../../src/application/use-cases/list-assistants'
import { ListAppointmentsUseCase } from '../../src/application/use-cases/list-appointments'
import { ListAvailabilityUseCase } from '../../src/application/use-cases/availability/list-availability'
import { ListBlockedSlotsUseCase } from '../../src/application/use-cases/availability/list-blocked-slots'
import { ListUpcomingBlockedSlotsUseCase } from '../../src/application/use-cases/availability/list-upcoming-blocked-slots'
import { CreateBulkBlockedSlotsUseCase } from '../../src/application/use-cases/availability/create-bulk-blocked-slots'
import { CreateBulkAvailabilityUseCase } from '../../src/application/use-cases/availability/create-bulk-availability'
import { ListPatientsUseCase } from '../../src/application/use-cases/list-patients'
import { ListServicesUseCase } from '../../src/application/use-cases/list-services'
import { ReactivateAssistantUseCase } from '../../src/application/use-cases/reactivate-assistant'
import { ScheduleAppointmentUseCase } from '../../src/application/use-cases/schedule-appointment'
import { ToggleAvailabilityActiveUseCase } from '../../src/application/use-cases/availability/toggle-availability-active'
import { UpdateAppointmentUseCase } from '../../src/application/use-cases/update-appointment'
import { DrizzleProfessionalDirectory } from '../../src/infrastructure/repositories/drizzle-professional-directory'
import { UpdateAvailabilityUseCase } from '../../src/application/use-cases/availability/update-availability'
import { UpdateAssistantUseCase } from '../../src/application/use-cases/update-assistant'
import { UpdatePatientUseCase } from '../../src/application/use-cases/update-patient'
import { UpdateServiceUseCase } from '../../src/application/use-cases/update-service'
import { CreatePublicBookingUseCase } from '../../src/application/use-cases/booking/create-public-booking'
import { GetPublicServicesUseCase } from '../../src/application/use-cases/booking/get-public-services'
import { GetPublicSlotsUseCase } from '../../src/application/use-cases/booking/get-public-slots'
import { CreatePreEvaluationFormUseCase } from '../../src/application/use-cases/pre-evaluation-forms/create-pre-evaluation-form'
import { UploadPreEvaluationAttachmentUseCase } from '../../src/application/use-cases/pre-evaluation-forms/upload-pre-evaluation-attachment'
import { ListPreEvaluationFormsUseCase } from '../../src/application/use-cases/pre-evaluation-forms/list-pre-evaluation-forms'
import { GetPreEvaluationFormDetailUseCase } from '../../src/application/use-cases/pre-evaluation-forms/get-pre-evaluation-form-detail'
import { LinkPreEvaluationFormToPatientUseCase } from '../../src/application/use-cases/pre-evaluation-forms/link-pre-evaluation-form-to-patient'
import { CreatePatientFromPreEvaluationFormUseCase } from '../../src/application/use-cases/pre-evaluation-forms/create-patient-from-pre-evaluation-form'
import { DeletePreEvaluationFormUseCase } from '../../src/application/use-cases/pre-evaluation-forms/delete-pre-evaluation-form'
import { StartConsultationUseCase } from '../../src/application/use-cases/consultations/start-consultation'
import { UpdateConsultationUseCase } from '../../src/application/use-cases/consultations/update-consultation'
import { CompleteConsultationUseCase } from '../../src/application/use-cases/consultations/complete-consultation'
import { GetConsultationByAppointmentUseCase } from '../../src/application/use-cases/consultations/get-consultation-by-appointment'
import { ListPatientConsultationsUseCase } from '../../src/application/use-cases/consultations/list-patient-consultations'
import { ListTreatmentTemplatesUseCase } from '../../src/application/use-cases/consultations/list-treatment-templates'
import { CreateTreatmentTemplateUseCase } from '../../src/application/use-cases/consultations/create-treatment-template'
import { DeleteTreatmentTemplateUseCase } from '../../src/application/use-cases/consultations/delete-treatment-template'
import { CreatePaymentUseCase } from '../../src/application/use-cases/finances/create-payment'
import { ListPaymentsUseCase } from '../../src/application/use-cases/finances/list-payments'
import { UpdatePaymentUseCase } from '../../src/application/use-cases/finances/update-payment'
import { DeletePaymentUseCase } from '../../src/application/use-cases/finances/delete-payment'
import { CreateExpenseUseCase } from '../../src/application/use-cases/finances/create-expense'
import { ListExpensesUseCase } from '../../src/application/use-cases/finances/list-expenses'
import { UpdateExpenseUseCase } from '../../src/application/use-cases/finances/update-expense'
import { DeleteExpenseUseCase } from '../../src/application/use-cases/finances/delete-expense'
import { CreateExpenseCategoryUseCase } from '../../src/application/use-cases/finances/create-expense-category'
import { ListExpenseCategoriesUseCase } from '../../src/application/use-cases/finances/list-expense-categories'
import { UpdateExpenseCategoryUseCase } from '../../src/application/use-cases/finances/update-expense-category'
import { GetFinanceSummaryUseCase } from '../../src/application/use-cases/finances/get-finance-summary'
import { DrizzleTreatmentTemplateRepository } from '../../src/infrastructure/repositories/drizzle-treatment-template-repository'
import { DrizzleAppointmentRepository } from '../../src/infrastructure/repositories/drizzle-appointment-repository'
import { DrizzleAssistantRepository } from '../../src/infrastructure/repositories/drizzle-assistant-repository'
import { DrizzleAvailabilityRepository } from '../../src/infrastructure/repositories/drizzle-availability-repository'
import { DrizzlePatientRepository } from '../../src/infrastructure/repositories/drizzle-patient-repository'
import { CreatePresurgicalFormUseCase } from '../../src/application/use-cases/presurgical-forms/create-presurgical-form'
import { ListPresurgicalFormsUseCase } from '../../src/application/use-cases/presurgical-forms/list-presurgical-forms'
import { GetPresurgicalFormDetailUseCase } from '../../src/application/use-cases/presurgical-forms/get-presurgical-form-detail'
import { MarkPresurgicalFormReviewedUseCase } from '../../src/application/use-cases/presurgical-forms/mark-presurgical-form-reviewed'
import { DrizzlePresurgicalFormRepository } from '../../src/infrastructure/repositories/drizzle-presurgical-form-repository'
import { PRESURGICAL_CONSENT_TEXT_VERSION } from '../../src/presentation/validators/presurgical-form'
import { DrizzlePreEvaluationFormRepository } from '../../src/infrastructure/repositories/drizzle-pre-evaluation-form-repository'
import { DrizzleServiceRepository } from '../../src/infrastructure/repositories/drizzle-service-repository'
import { DrizzleConsultationRepository } from '../../src/infrastructure/repositories/drizzle-consultation-repository'
import { DrizzlePaymentRepository } from '../../src/infrastructure/repositories/drizzle-payment-repository'
import { DrizzleExpenseRepository } from '../../src/infrastructure/repositories/drizzle-expense-repository'
import { DrizzleExpenseCategoryRepository } from '../../src/infrastructure/repositories/drizzle-expense-category-repository'
import { DrizzleFinanceReportRepository } from '../../src/infrastructure/repositories/drizzle-finance-report-repository'
import { DrizzleInventoryRepository } from '../../src/infrastructure/repositories/drizzle-inventory-repository'
import {
  CreateInventoryItemUseCase,
  CreateInventorySupplierUseCase,
  GetInventoryItemLotsUseCase,
  GetInventoryItemUseCase,
  GetInventorySummaryUseCase,
  ListInventoryItemsUseCase,
  ListInventoryMovementsUseCase,
  ListInventorySuppliersUseCase,
  RecordInventoryMovementUseCase,
  UpdateInventoryItemUseCase,
  UpdateInventorySupplierUseCase,
} from '../../src/application/use-cases/inventory/inventory-use-cases'
import { NetlifyBlobsAttachmentStorage } from '../../src/infrastructure/storage/netlify-blobs-attachment-storage'
import { ResendNotificationService } from '../../src/infrastructure/notifications/resend-notification-service'
import { SafeErrorLogger } from '../../src/infrastructure/logging/safe-error-logger'
import { R2AttachmentStorage, type R2BucketLike } from '../../src/infrastructure/storage/r2-attachment-storage'
import type { AttachmentStoragePort } from '../../src/application/ports/attachment-storage'
import { getRequestScope, type RequestScope } from '../../src/infrastructure/runtime/request-scope'
import { IS_CLOUDFLARE_BUILD } from '../../src/infrastructure/runtime/build-target'

interface AttachmentStorages {
  attachmentStorage: AttachmentStoragePort
  consultationAttachmentStorage: AttachmentStoragePort
}

const createServerServices = ({ attachmentStorage, consultationAttachmentStorage }: AttachmentStorages) => {
  const patientRepository = new DrizzlePatientRepository()
  const serviceRepository = new DrizzleServiceRepository()
  const assistantRepository = new DrizzleAssistantRepository()
  const appointmentRepository = new DrizzleAppointmentRepository()
  const availabilityRepository = new DrizzleAvailabilityRepository()
  const preEvaluationFormRepository = new DrizzlePreEvaluationFormRepository()
  const presurgicalFormRepository = new DrizzlePresurgicalFormRepository()
  const consultationRepository = new DrizzleConsultationRepository()
  const treatmentTemplateRepository = new DrizzleTreatmentTemplateRepository()
  const paymentRepository = new DrizzlePaymentRepository()
  const expenseRepository = new DrizzleExpenseRepository()
  const expenseCategoryRepository = new DrizzleExpenseCategoryRepository()
  const financeReportRepository = new DrizzleFinanceReportRepository()
  const inventoryRepository = new DrizzleInventoryRepository()
  const notificationService = new ResendNotificationService()
  const errorLogger = new SafeErrorLogger()

  const scheduleAppointmentUseCase = new ScheduleAppointmentUseCase(
    appointmentRepository,
    patientRepository,
    serviceRepository,
    availabilityRepository,
    new DrizzleProfessionalDirectory(),
  )
  const changeAppointmentStatusUseCase = new ChangeAppointmentStatusUseCase(appointmentRepository)

  return {
    repositories: {
      patientRepository,
      serviceRepository,
      assistantRepository,
      appointmentRepository,
      availabilityRepository,
      consultationRepository,
    },
    patients: {
      listPatientsUseCase: new ListPatientsUseCase(patientRepository),
      getPatientDetailUseCase: new GetPatientDetailUseCase(patientRepository),
      createPatientUseCase: new CreatePatientUseCase(patientRepository),
      updatePatientUseCase: new UpdatePatientUseCase(patientRepository),
    },
    services: {
      listServicesUseCase: new ListServicesUseCase(serviceRepository),
      getServiceDetailUseCase: new GetServiceDetailUseCase(serviceRepository),
      createServiceUseCase: new CreateServiceUseCase(serviceRepository),
      updateServiceUseCase: new UpdateServiceUseCase(serviceRepository),
      deleteServiceUseCase: new DeleteServiceUseCase(serviceRepository),
    },
    availability: {
      listAvailabilityUseCase: new ListAvailabilityUseCase(availabilityRepository),
      listBlockedSlotsUseCase: new ListBlockedSlotsUseCase(availabilityRepository),
      listUpcomingBlockedSlotsUseCase: new ListUpcomingBlockedSlotsUseCase(availabilityRepository),
      createAvailabilityUseCase: new CreateAvailabilityUseCase(availabilityRepository),
      createBulkAvailabilityUseCase: new CreateBulkAvailabilityUseCase(availabilityRepository),
      updateAvailabilityUseCase: new UpdateAvailabilityUseCase(availabilityRepository),
      toggleAvailabilityActiveUseCase: new ToggleAvailabilityActiveUseCase(availabilityRepository),
      createBlockedSlotUseCase: new CreateBlockedSlotUseCase(availabilityRepository),
      createBulkBlockedSlotsUseCase: new CreateBulkBlockedSlotsUseCase(availabilityRepository),
      deleteBlockedSlotUseCase: new DeleteBlockedSlotUseCase(availabilityRepository),
    },
    assistants: {
      listAssistantsUseCase: new ListAssistantsUseCase(assistantRepository),
      createAssistantUseCase: new CreateAssistantUseCase(assistantRepository),
      updateAssistantUseCase: new UpdateAssistantUseCase(assistantRepository),
      deactivateAssistantUseCase: new DeactivateAssistantUseCase(assistantRepository),
      reactivateAssistantUseCase: new ReactivateAssistantUseCase(assistantRepository),
      deleteAssistantUseCase: new DeleteAssistantUseCase(assistantRepository),
    },
    appointments: {
      scheduleAppointmentUseCase,
      listAppointmentsUseCase: new ListAppointmentsUseCase(appointmentRepository),
      getAppointmentDetailUseCase: new GetAppointmentDetailUseCase(
        appointmentRepository,
        patientRepository,
        serviceRepository,
        paymentRepository,
      ),
      getTodayAppointmentsUseCase: new GetTodayAppointmentsUseCase(
        appointmentRepository,
        patientRepository,
        serviceRepository,
      ),
      updateAppointmentUseCase: new UpdateAppointmentUseCase(
        appointmentRepository,
        serviceRepository,
        scheduleAppointmentUseCase,
      ),
      cancelAppointmentUseCase: new CancelAppointmentUseCase(appointmentRepository),
      changeAppointmentStatusUseCase,
      getAppointmentStatsUseCase: new GetAppointmentStatsUseCase(appointmentRepository),
      getAppointmentAvailableSlotsUseCase: new GetAppointmentAvailableSlotsUseCase(
        appointmentRepository,
        availabilityRepository,
        serviceRepository,
      ),
    },
    dashboard: {
      getDashboardSummaryUseCase: new GetDashboardSummaryUseCase(appointmentRepository),
    },
    booking: {
      getPublicServicesUseCase: new GetPublicServicesUseCase(serviceRepository),
      getPublicSlotsUseCase: new GetPublicSlotsUseCase(
        appointmentRepository,
        availabilityRepository,
        serviceRepository,
      ),
      createPublicBookingUseCase: new CreatePublicBookingUseCase(
        patientRepository,
        serviceRepository,
        scheduleAppointmentUseCase,
        errorLogger,
      ),
    },
    presurgicalForms: {
      createPresurgicalFormUseCase: new CreatePresurgicalFormUseCase(
        patientRepository,
        presurgicalFormRepository,
        PRESURGICAL_CONSENT_TEXT_VERSION,
      ),
      listPresurgicalFormsUseCase: new ListPresurgicalFormsUseCase(presurgicalFormRepository),
      getPresurgicalFormDetailUseCase: new GetPresurgicalFormDetailUseCase(presurgicalFormRepository),
      markPresurgicalFormReviewedUseCase: new MarkPresurgicalFormReviewedUseCase(
        presurgicalFormRepository,
      ),
    },
    preEvaluationForms: {
      createPreEvaluationFormUseCase: new CreatePreEvaluationFormUseCase(
        patientRepository,
        preEvaluationFormRepository,
        notificationService,
        (work) => getRequestScope()?.waitUntil(work),
        errorLogger,
      ),
      uploadPreEvaluationAttachmentUseCase: new UploadPreEvaluationAttachmentUseCase(
        attachmentStorage,
      ),
      listPreEvaluationFormsUseCase: new ListPreEvaluationFormsUseCase(preEvaluationFormRepository),
      getPreEvaluationFormDetailUseCase: new GetPreEvaluationFormDetailUseCase(
        preEvaluationFormRepository,
      ),
      linkPreEvaluationFormToPatientUseCase: new LinkPreEvaluationFormToPatientUseCase(
        preEvaluationFormRepository,
        patientRepository,
      ),
      createPatientFromPreEvaluationFormUseCase: new CreatePatientFromPreEvaluationFormUseCase(
        preEvaluationFormRepository,
        patientRepository,
      ),
      deletePreEvaluationFormUseCase: new DeletePreEvaluationFormUseCase(
        preEvaluationFormRepository,
      ),
      attachmentStorage,
    },
    consultations: {
      startConsultationUseCase: new StartConsultationUseCase(
        consultationRepository,
        appointmentRepository,
      ),
      updateConsultationUseCase: new UpdateConsultationUseCase(consultationRepository),
      completeConsultationUseCase: new CompleteConsultationUseCase(
        consultationRepository,
        changeAppointmentStatusUseCase,
      ),
      getConsultationByAppointmentUseCase: new GetConsultationByAppointmentUseCase(
        consultationRepository,
      ),
      listPatientConsultationsUseCase: new ListPatientConsultationsUseCase(consultationRepository),
      listTreatmentTemplatesUseCase: new ListTreatmentTemplatesUseCase(treatmentTemplateRepository),
      createTreatmentTemplateUseCase: new CreateTreatmentTemplateUseCase(treatmentTemplateRepository),
      deleteTreatmentTemplateUseCase: new DeleteTreatmentTemplateUseCase(treatmentTemplateRepository),
      attachmentStorage: consultationAttachmentStorage,
    },
    finances: {
      getFinanceSummaryUseCase: new GetFinanceSummaryUseCase(financeReportRepository),
      listPaymentsUseCase: new ListPaymentsUseCase(paymentRepository),
      createPaymentUseCase: new CreatePaymentUseCase(
        paymentRepository,
        appointmentRepository,
        patientRepository,
        consultationRepository,
      ),
      updatePaymentUseCase: new UpdatePaymentUseCase(
        paymentRepository,
        appointmentRepository,
        patientRepository,
        consultationRepository,
      ),
      deletePaymentUseCase: new DeletePaymentUseCase(paymentRepository),
      listExpensesUseCase: new ListExpensesUseCase(expenseRepository),
      createExpenseUseCase: new CreateExpenseUseCase(expenseRepository, expenseCategoryRepository),
      updateExpenseUseCase: new UpdateExpenseUseCase(expenseRepository, expenseCategoryRepository),
      deleteExpenseUseCase: new DeleteExpenseUseCase(expenseRepository),
      listExpenseCategoriesUseCase: new ListExpenseCategoriesUseCase(expenseCategoryRepository),
      createExpenseCategoryUseCase: new CreateExpenseCategoryUseCase(expenseCategoryRepository),
      updateExpenseCategoryUseCase: new UpdateExpenseCategoryUseCase(expenseCategoryRepository),
    },
    inventory: {
      listItemsUseCase: new ListInventoryItemsUseCase(inventoryRepository),
      getItemUseCase: new GetInventoryItemUseCase(inventoryRepository),
      createItemUseCase: new CreateInventoryItemUseCase(inventoryRepository),
      updateItemUseCase: new UpdateInventoryItemUseCase(inventoryRepository),
      getLotsUseCase: new GetInventoryItemLotsUseCase(inventoryRepository),
      listMovementsUseCase: new ListInventoryMovementsUseCase(inventoryRepository),
      recordMovementUseCase: new RecordInventoryMovementUseCase(inventoryRepository),
      getSummaryUseCase: new GetInventorySummaryUseCase(inventoryRepository),
      listSuppliersUseCase: new ListInventorySuppliersUseCase(inventoryRepository),
      createSupplierUseCase: new CreateInventorySupplierUseCase(inventoryRepository),
      updateSupplierUseCase: new UpdateInventorySupplierUseCase(inventoryRepository),
    },
    calendar: {
      getCalendarMonthUseCase: new GetCalendarMonthUseCase(appointmentRepository),
      getCalendarDayUseCase: new GetCalendarDayUseCase(
        appointmentRepository,
        availabilityRepository,
        patientRepository,
        serviceRepository,
      ),
      getCalendarWeekUseCase: new GetCalendarWeekUseCase(
        appointmentRepository,
        availabilityRepository,
        patientRepository,
        serviceRepository,
      ),
    },
  }
}

type ServerServices = ReturnType<typeof createServerServices>

const SERVICES_CACHE_KEY = 'serverServices'
let nodeServices: ServerServices | null = null

// Node: adjuntos en Netlify Blobs (con fallback a disco), como antes.
const createNodeAttachmentStorages = (): AttachmentStorages => ({
  attachmentStorage: new NetlifyBlobsAttachmentStorage(),
  consultationAttachmentStorage: new NetlifyBlobsAttachmentStorage('consultation-attachments'),
})

// Workers sin binding ATTACHMENTS: falla al usar adjuntos. Nunca cae a disco en silencio.
const missingAttachmentStorage: AttachmentStoragePort = {
  store: async () => {
    throw new Error('R2 binding ATTACHMENTS is not configured.')
  },
  get: async () => {
    throw new Error('R2 binding ATTACHMENTS is not configured.')
  },
}

// Workers: adjuntos en R2, solo si el binding existe.
const createWorkersAttachmentStorages = (scope: RequestScope): AttachmentStorages => {
  const bucket = scope.env.ATTACHMENTS as R2BucketLike | undefined

  if (!bucket) {
    return {
      attachmentStorage: missingAttachmentStorage,
      consultationAttachmentStorage: missingAttachmentStorage,
    }
  }

  return {
    attachmentStorage: new R2AttachmentStorage(bucket, 'pre-evaluation-attachments'),
    consultationAttachmentStorage: new R2AttachmentStorage(bucket, 'consultation-attachments'),
  }
}

// Node: un contenedor singleton (igual que antes). Workers: un contenedor por request,
// guardado en el ambito del request para que dos requests nunca compartan clientes.
const resolveServerServices = (): ServerServices => {
  const scope = getRequestScope()

  if (!scope) {
    // Cloudflare sin ambito: no hay bindings. El contenedor Node usaria Netlify Blobs y podria
    // dar por guardado un adjunto que nunca se almaceno. Mejor fallar.
    if (IS_CLOUDFLARE_BUILD) {
      throw new Error('Request scope is missing on Cloudflare; refusing the Node service container.')
    }

    nodeServices ??= createServerServices(createNodeAttachmentStorages())
    return nodeServices
  }

  const cached = scope.cache.get(SERVICES_CACHE_KEY) as ServerServices | undefined

  if (cached) {
    return cached
  }

  const services = createServerServices(createWorkersAttachmentStorages(scope))
  scope.cache.set(SERVICES_CACHE_KEY, services)

  return services
}

// Mismo objeto que antes: las rutas no cambian. Cada grupo se resuelve en el contenedor del request actual.
export const serverServiceLocator = {
  get repositories() {
    return resolveServerServices().repositories
  },
  get patients() {
    return resolveServerServices().patients
  },
  get services() {
    return resolveServerServices().services
  },
  get availability() {
    return resolveServerServices().availability
  },
  get assistants() {
    return resolveServerServices().assistants
  },
  get appointments() {
    return resolveServerServices().appointments
  },
  get dashboard() {
    return resolveServerServices().dashboard
  },
  get booking() {
    return resolveServerServices().booking
  },
  get preEvaluationForms() {
    return resolveServerServices().preEvaluationForms
  },
  get presurgicalForms() {
    return resolveServerServices().presurgicalForms
  },
  get consultations() {
    return resolveServerServices().consultations
  },
  get finances() {
    return resolveServerServices().finances
  },
  get inventory() {
    return resolveServerServices().inventory
  },
  get calendar() {
    return resolveServerServices().calendar
  },
}
