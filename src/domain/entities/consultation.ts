export interface ConsultationAdditionalExam {
  name: string
  findings: string
}

export interface ConsultationDiagnosis {
  description: string
  cie10Code: string | null
  type: 'presuntivo' | 'definitivo' | 'recurrente'
}

export interface ConsultationMedication {
  name: string
  dose: string | null
  route: string | null
  frequency: string | null
  duration: string | null
  additionalInfo: string | null
  isUsualMedication: boolean
}

export type ConsultationStatus = 'draft' | 'completed'

export interface Consultation {
  id: string
  organizationId: string
  appointmentId: string
  patientId: string
  createdBy: string

  // Anamnesis
  anamnesisText: string | null
  attachmentKeys: string[]

  // Examen físico
  bloodPressure: string | null
  heartRate: number | null
  respiratoryRate: number | null
  oxygenSaturation: number | null
  temperature: string | null
  additionalExams: ConsultationAdditionalExam[]

  // Diagnóstico
  diagnoses: ConsultationDiagnosis[]
  appreciation: string | null

  // Plan
  medications: ConsultationMedication[]
  treatmentPlan: string | null
  auxiliaryExams: string[]

  status: ConsultationStatus
  completedAt: Date | null

  createdAt: Date
  updatedAt: Date
}
