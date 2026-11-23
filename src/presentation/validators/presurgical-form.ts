import { z } from 'zod'
import {
  presurgicalConditionValues,
  presurgicalMedicationFlagValues,
} from '../../domain/value-objects/presurgical-form-options'

export const PRESURGICAL_CONSENT_TEXT_VERSION = '2026-11-v1'

const yesNo = z.enum(['yes', 'no'])
const yesNoUnknown = z.enum(['yes', 'no', 'unknown'])
const yesNoBefore = z.enum(['yes', 'no', 'before'])

const optionalText = (max: number) =>
  z
    .string()
    .trim()
    .max(max)
    .nullable()
    .optional()
    .transform((value) => (value ? value : null))

export const presurgicalAnswersSchema = z.object({
  symptoms: z.object({
    feverOrInfection: yesNo,
    newShortnessOfBreath: yesNo,
    chestPain: yesNo,
    faintingOrSwelling: yesNo,
    severeReflux: yesNo,
    details: optionalText(2000),
  }),
  conditions: z.array(z.enum(presurgicalConditionValues)).max(presurgicalConditionValues.length),
  conditionsDetails: optionalText(2000),
  history: z.object({
    hospitalized: yesNo,
    previousSurgeries: yesNo,
    surgeries: z
      .array(
        z.object({
          procedure: z.string().trim().min(1).max(200),
          anesthesiaType: optionalText(120),
          complications: optionalText(300),
        }),
      )
      .max(15),
    intubationDifficulty: yesNoUnknown,
    familyAnesthesiaReaction: yesNoUnknown,
    postoperativeNausea: yesNo,
    details: optionalText(2000),
  }),
  allergies: z.object({
    drugAllergy: yesNo,
    otherAllergy: yesNo,
    items: z
      .array(
        z.object({
          substance: z.string().trim().min(1).max(200),
          reaction: optionalText(200),
          notes: optionalText(300),
        }),
      )
      .min(1, 'Indica tus alergias o escribe "No conocidas".')
      .max(15),
  }),
  risks: z.object({
    bleeding: yesNo,
    thrombosis: yesNo,
    implantedDevice: yesNo,
    dentalOrMouth: yesNo,
    activeInfection: yesNo,
    details: optionalText(2000),
  }),
  medications: z.object({
    items: z
      .array(
        z.object({
          name: z.string().trim().min(1).max(200),
          dose: optionalText(100),
          frequency: optionalText(200),
        }),
      )
      .max(30),
    flags: z.array(z.enum(presurgicalMedicationFlagValues)).max(presurgicalMedicationFlagValues.length),
    flagsDetails: optionalText(2000),
  }),
  substances: z.object({
    tobacco: yesNoBefore,
    tobaccoDetails: optionalText(300),
    vaping: yesNoBefore,
    vapingDetails: optionalText(300),
    alcohol: yesNoBefore,
    alcoholDetails: optionalText(300),
    recreational: z.enum(['yes', 'no', 'private']),
    recreationalDetails: optionalText(300),
  }),
  recovery: z.object({
    pregnancy: z.enum(['yes', 'no', 'not_applicable']),
    lastMenstrualPeriod: optionalText(60),
    usesEquipment: yesNo,
    equipmentDetails: optionalText(300),
    needsMobilityHelp: yesNo,
    mobilityDetails: optionalText(300),
    companion: yesNoUnknown,
    companionDetails: optionalText(300),
    healthChangesSinceScheduling: yesNo,
    healthChangesDetails: optionalText(1000),
  }),
})

export const presurgicalFormSchema = z.object({
  // Seccion 1: datos del paciente y del procedimiento
  fullName: z.string().trim().min(3, 'Ingresa tus nombres y apellidos.').max(180),
  documentId: z.string().trim().min(6, 'Ingresa tu DNI o CE.').max(40),
  birthDate: z
    .string()
    .trim()
    .regex(/^\d{4}-\d{2}-\d{2}$/, 'Formato de fecha invalido (AAAA-MM-DD).')
    .nullable()
    .optional()
    .transform((value) => (value ? value : null)),
  phone: z.string().trim().min(6, 'Ingresa un telefono valido.').max(40),
  email: z
    .string()
    .trim()
    .email('Email invalido.')
    .max(255)
    .nullable()
    .optional()
    .or(z.literal(''))
    .transform((value) => (value ? value : null)),
  emergencyContact: optionalText(255),
  emergencyRelation: optionalText(80),
  proposedProcedure: z.string().trim().min(3, 'Indica el procedimiento propuesto.').max(255),
  scheduledDateAndFacility: optionalText(255),
  attendingDoctor: optionalText(180),
  weightKg: z.number().min(1).max(500).nullable().optional().transform((value) => value ?? null),
  heightCm: z.number().min(30).max(260).nullable().optional().transform((value) => value ?? null),
  occupation: optionalText(180),

  // Secciones 2 a 9
  answers: presurgicalAnswersSchema,

  // Seccion 10: confirmacion (sin firma)
  declarantName: z.string().trim().min(3, 'Ingresa el nombre del paciente o representante.').max(180),
  declarantDocumentId: z.string().trim().min(6, 'Ingresa el DNI o CE.').max(40),
  consentAccepted: z.literal(true, { message: 'Debes aceptar la declaracion para enviar.' }),

  publicSecurityToken: z.string().min(1, 'Solicitud invalida.'),
  website: z.string().max(200).nullable().optional(),
})

export const presurgicalFormListQuerySchema = z.object({
  search: z.string().trim().max(120).optional().default(''),
  filter: z.enum(['all', 'pending_review', 'reviewed']).optional().default('all'),
  page: z.coerce.number().int().min(1).optional().default(1),
  pageSize: z.coerce.number().int().min(1).max(50).optional().default(10),
})

export type PresurgicalFormInput = z.infer<typeof presurgicalFormSchema>
