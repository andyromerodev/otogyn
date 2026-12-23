import type {
  PresurgicalCondition,
  PresurgicalMedicationFlag,
} from '../domain/value-objects/presurgical-form-options'

export const presurgicalConditionLabels: Record<PresurgicalCondition, string> = {
  none: 'Ninguna',
  hypertension: 'Presión alta',
  heart_disease: 'Enfermedad del corazón',
  arrhythmia: 'Arritmia',
  infarct_angina: 'Infarto / angina',
  heart_failure: 'Insuficiencia cardiaca',
  asthma: 'Asma',
  copd: 'EPOC / bronquitis crónica',
  sleep_apnea: 'Apnea del sueño',
  cpap: 'Usa CPAP',
  diabetes: 'Diabetes',
  kidney_disease: 'Enfermedad renal',
  liver_disease: 'Enfermedad hepática',
  epilepsy: 'Convulsiones / epilepsia',
  stroke_neurological: 'ACV / enfermedad neurológica',
  thyroid: 'Tiroides',
  reflux_ulcer: 'Reflujo / úlcera',
  cancer: 'Cáncer',
  anemia: 'Anemia',
  bleeding_disorder: 'Problemas de coagulación o sangrado',
  thrombosis: 'Trombosis / embolia',
  autoimmune: 'Enfermedad autoinmune',
  anxiety_depression: 'Ansiedad / depresión',
  other: 'Otra enfermedad',
}

export const presurgicalMedicationFlagLabels: Record<PresurgicalMedicationFlag, string> = {
  anticoagulant: 'Anticoagulante',
  aspirin_antiplatelet: 'Aspirina / antiagregante',
  insulin_diabetes: 'Insulina / medicamento para diabetes',
  corticosteroid: 'Corticoide',
  glp1: 'Medicamento tipo GLP-1 (p. ej., semaglutida)',
  anticonvulsant: 'Anticonvulsivo',
  contraceptive_hormonal: 'Anticonceptivo / terapia hormonal',
  supplements_herbs: 'Suplementos o hierbas',
}

const answerLabels: Record<string, string> = {
  yes: 'Sí',
  no: 'No',
  unknown: 'No sabe',
  before: 'Antes',
  private: 'Prefiere conversarlo en privado',
  not_applicable: 'No aplica',
}

/** Enlace publico del formulario que se comparte con el paciente (sitio de la clinica). */
export const PRESURGICAL_FORM_PUBLIC_URL = 'https://tamayoclinic.com/formulario-prequirurgico'

export const presurgicalShareMessage = (url: string = PRESURGICAL_FORM_PUBLIC_URL) =>
  `Hola, le comparto el formulario de antecedentes prequirúrgicos de la Dra. Tamayo. Por favor complételo antes de su procedimiento: ${url}`

export const presurgicalWhatsAppShareUrl = (message: string = presurgicalShareMessage()) =>
  `https://wa.me/?text=${encodeURIComponent(message)}`

export const presurgicalAnswerLabel = (value: string | null | undefined) =>
  value ? (answerLabels[value] ?? value) : '—'

export const presurgicalStatusLabel = (status: string) =>
  status === 'reviewed' ? 'Revisada' : 'Pendiente de revisión'

/** Respuestas que el equipo debe mirar primero (cualquier "Sí" en síntomas, riesgos o anestesia). */
export const presurgicalAlertCount = (answers: {
  symptoms: Record<string, string | null>
  risks: Record<string, string | null>
  history: { intubationDifficulty: string; familyAnesthesiaReaction: string; postoperativeNausea: string }
}) => {
  const yes = (value: string | null) => value === 'yes'
  return (
    ['feverOrInfection', 'newShortnessOfBreath', 'chestPain', 'faintingOrSwelling', 'severeReflux'].filter((key) =>
      yes(answers.symptoms[key] ?? null),
    ).length +
    ['bleeding', 'thrombosis', 'implantedDevice', 'dentalOrMouth', 'activeInfection'].filter((key) =>
      yes(answers.risks[key] ?? null),
    ).length +
    [
      answers.history.intubationDifficulty,
      answers.history.familyAnesthesiaReaction,
      answers.history.postoperativeNausea,
    ].filter(yes).length
  )
}
