export const presurgicalConditionValues = [
  'none',
  'hypertension',
  'heart_disease',
  'arrhythmia',
  'infarct_angina',
  'heart_failure',
  'asthma',
  'copd',
  'sleep_apnea',
  'cpap',
  'diabetes',
  'kidney_disease',
  'liver_disease',
  'epilepsy',
  'stroke_neurological',
  'thyroid',
  'reflux_ulcer',
  'cancer',
  'anemia',
  'bleeding_disorder',
  'thrombosis',
  'autoimmune',
  'anxiety_depression',
  'other',
] as const

export const presurgicalMedicationFlagValues = [
  'anticoagulant',
  'aspirin_antiplatelet',
  'insulin_diabetes',
  'corticosteroid',
  'glp1',
  'anticonvulsant',
  'contraceptive_hormonal',
  'supplements_herbs',
] as const

export const presurgicalStatusValues = ['pending_review', 'reviewed'] as const

export type PresurgicalCondition = (typeof presurgicalConditionValues)[number]
export type PresurgicalMedicationFlag = (typeof presurgicalMedicationFlagValues)[number]
export type PresurgicalStatus = (typeof presurgicalStatusValues)[number]
