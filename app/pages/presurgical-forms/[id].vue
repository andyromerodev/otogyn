<script setup lang="ts">
import type { PresurgicalForm } from '../../../src/domain/entities/presurgical-form'
import {
  presurgicalAnswerLabel,
  presurgicalConditionLabels,
  presurgicalMedicationFlagLabels,
  presurgicalStatusLabel,
} from '../../../src/presentation/presurgical-form-labels'

definePageMeta({
  middleware: 'auth',
})

interface Row {
  label: string
  value: string
  alert?: boolean
}

const route = useRoute()
const formId = String(route.params.id)

const { data: form, error, refresh } = await useFetch<PresurgicalForm>(`/api/presurgical-forms/${formId}`, {
  server: false,
})

const marking = ref(false)
const actionError = ref('')

const markReviewed = async () => {
  marking.value = true
  actionError.value = ''
  try {
    await $fetch(`/api/presurgical-forms/${formId}/review`, { method: 'POST' })
    await refresh()
  } catch {
    actionError.value = 'No se pudo marcar como revisada.'
  } finally {
    marking.value = false
  }
}

const formatDate = (value: Date | string | null) =>
  value ? new Date(value).toLocaleString('es-PE', { dateStyle: 'long', timeStyle: 'short' }) : '—'

const text = (value: string | number | null | undefined) =>
  value === null || value === undefined || value === '' ? '—' : String(value)

const yesNoRow = (label: string, value: string | null | undefined, alertOn: string[] = ['yes']): Row => ({
  label,
  value: presurgicalAnswerLabel(value),
  alert: !!value && alertOn.includes(value),
})

const sections = computed<{ title: string; rows: Row[]; items?: { title: string; lines: string[] }[] }[]>(() => {
  const current = form.value
  if (!current) return []
  const a = current.answers

  return [
    {
      title: '1. Datos del paciente y del procedimiento',
      rows: [
        { label: 'Nombres y apellidos', value: text(current.fullName) },
        { label: 'DNI / CE', value: text(current.documentId) },
        { label: 'Fecha de nacimiento', value: text(current.birthDate) },
        { label: 'Teléfono', value: text(current.phone) },
        { label: 'Correo electrónico', value: text(current.email) },
        {
          label: 'Contacto de emergencia',
          value: [current.emergencyContact, current.emergencyRelation].filter(Boolean).join(' · ') || '—',
        },
        { label: 'Procedimiento propuesto', value: text(current.proposedProcedure) },
        { label: 'Fecha programada / clínica', value: text(current.scheduledDateAndFacility) },
        { label: 'Médico tratante', value: text(current.attendingDoctor) },
        { label: 'Peso (kg)', value: text(current.weightKg) },
        { label: 'Talla (cm)', value: text(current.heightCm) },
        { label: 'Ocupación', value: text(current.occupation) },
      ],
    },
    {
      title: '2. Síntomas o cambios recientes',
      rows: [
        yesNoRow('Fiebre, resfrío, tos, dolor de garganta o infección', a.symptoms.feverOrInfection),
        yesNoRow('Falta de aire nueva o que empeoró', a.symptoms.newShortnessOfBreath),
        yesNoRow('Dolor u opresión en el pecho', a.symptoms.chestPain),
        yesNoRow('Desmayos, palpitaciones o hinchazón de piernas', a.symptoms.faintingOrSwelling),
        yesNoRow('Acidez intensa, reflujo o dificultad para tragar', a.symptoms.severeReflux),
        { label: 'Detalles', value: text(a.symptoms.details) },
      ],
    },
    {
      title: '3. Enfermedades actuales o previas',
      rows: [
        {
          label: 'Marcadas',
          value: a.conditions.length
            ? a.conditions.map((value) => presurgicalConditionLabels[value] ?? value).join(', ')
            : 'Ninguna',
          alert: a.conditions.some((value) => value !== 'none'),
        },
        { label: 'Diagnóstico, año, tratamiento y especialista', value: text(a.conditionsDetails) },
      ],
    },
    {
      title: '4. Cirugías, hospitalizaciones y anestesia',
      rows: [
        yesNoRow('Hospitalizado por una enfermedad importante', a.history.hospitalized),
        yesNoRow('Cirugías o procedimientos con anestesia', a.history.previousSurgeries),
        yesNoRow('Dificultad de intubación, despertar prolongado o reacción', a.history.intubationDifficulty),
        yesNoRow('Reacción grave a anestesia (usted o familiar)', a.history.familyAnesthesiaReaction),
        yesNoRow('Náuseas o vómitos intensos tras cirugía', a.history.postoperativeNausea),
        { label: 'Explicación', value: text(a.history.details) },
      ],
      items: a.history.surgeries.map((surgery) => ({
        title: surgery.procedure,
        lines: [
          `Anestesia: ${text(surgery.anesthesiaType)}`,
          `Complicaciones: ${text(surgery.complications)}`,
        ],
      })),
    },
    {
      title: '5. Alergias y reacciones',
      rows: [
        yesNoRow('Alergia o reacción a medicamentos', a.allergies.drugAllergy),
        yesNoRow('Alergia a látex, adhesivos, antisépticos, alimentos u otra', a.allergies.otherAllergy),
      ],
      items: a.allergies.items.map((item) => ({
        title: item.substance,
        lines: [`Reacción: ${text(item.reaction)}`, `Año / observaciones: ${text(item.notes)}`],
      })),
    },
    {
      title: '6. Sangrado, coágulos, infecciones y dispositivos',
      rows: [
        yesNoRow('Sangra con facilidad o trastorno de coagulación', a.risks.bleeding),
        yesNoRow('Trombosis en piernas o embolia pulmonar', a.risks.thrombosis),
        yesNoRow('Marcapasos, desfibrilador, prótesis, stent o implante', a.risks.implantedDevice),
        yesNoRow('Prótesis dental, dientes flojos o dificultad para abrir la boca', a.risks.dentalOrMouth),
        yesNoRow('Infección activa o antibióticos actuales', a.risks.activeInfection),
        { label: 'Detalle', value: text(a.risks.details) },
      ],
    },
    {
      title: '7. Medicamentos, vitaminas y productos naturales',
      rows: [
        {
          label: 'Medicamentos de riesgo marcados',
          value: a.medications.flags.length
            ? a.medications.flags.map((value) => presurgicalMedicationFlagLabels[value] ?? value).join(', ')
            : 'Ninguno',
          alert: a.medications.flags.length > 0,
        },
        { label: 'Nombres y última dosis', value: text(a.medications.flagsDetails) },
      ],
      items: a.medications.items.map((item) => ({
        title: item.name,
        lines: [`Dosis: ${text(item.dose)}`, `Frecuencia / última toma: ${text(item.frequency)}`],
      })),
    },
    {
      title: '8. Tabaco, alcohol y otras sustancias',
      rows: [
        yesNoRow('Tabaco', a.substances.tobacco, ['yes', 'before']),
        { label: 'Detalle tabaco', value: text(a.substances.tobaccoDetails) },
        yesNoRow('Vapeador', a.substances.vaping, ['yes', 'before']),
        { label: 'Detalle vapeador', value: text(a.substances.vapingDetails) },
        yesNoRow('Alcohol', a.substances.alcohol, ['yes']),
        { label: 'Detalle alcohol', value: text(a.substances.alcoholDetails) },
        yesNoRow('Cannabis, cocaína, estimulantes u otras', a.substances.recreational, ['yes']),
        { label: 'Detalle sustancias', value: text(a.substances.recreationalDetails) },
      ],
    },
    {
      title: '9. Datos relevantes para la recuperación',
      rows: [
        yesNoRow('Embarazo o lactancia', a.recovery.pregnancy),
        { label: 'Última menstruación', value: text(a.recovery.lastMenstrualPeriod) },
        yesNoRow('CPAP, oxígeno, audífono u otro equipo', a.recovery.usesEquipment),
        { label: 'Equipo y frecuencia', value: text(a.recovery.equipmentDetails) },
        yesNoRow('Necesita ayuda para movilizarse', a.recovery.needsMobilityHelp),
        { label: 'Detalle movilidad', value: text(a.recovery.mobilityDetails) },
        yesNoRow('Adulto que pueda acompañarle', a.recovery.companion, ['no', 'unknown']),
        { label: 'Acompañante', value: text(a.recovery.companionDetails) },
        yesNoRow('Cambios en su salud desde que se programó la cirugía', a.recovery.healthChangesSinceScheduling),
        { label: 'Detalle y fecha', value: text(a.recovery.healthChangesDetails) },
      ],
    },
    {
      title: '10. Confirmación del paciente',
      rows: [
        { label: 'Nombre del paciente o representante', value: text(current.declarantName) },
        { label: 'DNI / CE', value: text(current.declarantDocumentId) },
        { label: 'Declaración aceptada', value: formatDate(current.consentAcceptedAt) },
        { label: 'Versión del texto', value: text(current.consentTextVersion) },
      ],
    },
  ]
})
</script>

<template>
  <div class="presurgical-detail">
    <NuxtLink to="/presurgical-forms" class="presurgical-back">← Fichas prequirúrgicas</NuxtLink>

    <p v-if="error" class="presurgical-error">No se pudo cargar la ficha.</p>

    <template v-else-if="form">
      <header class="presurgical-header">
        <div>
          <h1>{{ form.fullName }}</h1>
          <p>{{ form.proposedProcedure }} · recibida {{ formatDate(form.createdAt) }}</p>
          <p>
            {{ presurgicalStatusLabel(form.status) }}
            <template v-if="form.patientId">
              ·
              <NuxtLink :to="`/patients/${form.patientId}`">Ver paciente vinculado</NuxtLink>
            </template>
            <template v-else> · Sin paciente vinculado</template>
          </p>
        </div>
        <button
          v-if="form.status === 'pending_review'"
          type="button"
          class="presurgical-action"
          :disabled="marking"
          @click="markReviewed"
        >
          {{ marking ? 'Guardando...' : 'Marcar como revisada' }}
        </button>
      </header>

      <p v-if="actionError" class="presurgical-error">{{ actionError }}</p>

      <section v-for="section in sections" :key="section.title" class="presurgical-section">
        <h2>{{ section.title }}</h2>
        <dl>
          <div v-for="row in section.rows" :key="row.label" class="presurgical-row">
            <dt>{{ row.label }}</dt>
            <dd :class="{ 'presurgical-alert': row.alert }">{{ row.value }}</dd>
          </div>
        </dl>
        <ul v-if="section.items?.length" class="presurgical-items">
          <li v-for="(item, index) in section.items" :key="index">
            <strong>{{ item.title }}</strong>
            <span v-for="line in item.lines" :key="line">{{ line }}</span>
          </li>
        </ul>
      </section>
    </template>
  </div>
</template>

<style scoped>
.presurgical-detail {
  display: grid;
  gap: 1rem;
  padding-bottom: calc(4.45rem + 5.75rem + 1.5rem + env(safe-area-inset-bottom));
}

.presurgical-back,
.presurgical-detail a {
  color: #1f5f63;
  font-weight: 700;
}

.presurgical-header {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-start;
  justify-content: space-between;
  gap: 1rem;
}

.presurgical-header h1 {
  margin: 0;
  color: #1f5f63;
  font-size: 2rem;
  font-weight: 800;
}

.presurgical-header p {
  margin: 0.25rem 0 0;
  color: #6f9a9d;
}

.presurgical-action {
  border-radius: 999px;
  padding: 0.8rem 1.3rem;
  background: #1f5f63;
  color: #fff;
  font-weight: 700;
}

.presurgical-action:disabled {
  opacity: 0.6;
}

.presurgical-error {
  color: #b42318;
}

.presurgical-section {
  border: 1px solid #cfe4e1;
  border-radius: 1.4rem;
  padding: 1.1rem 1.2rem;
  background: rgba(255, 255, 255, 0.96);
}

.presurgical-section h2 {
  margin: 0 0 0.7rem;
  color: #1f5f63;
  font-size: 1.1rem;
  font-weight: 800;
}

.presurgical-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: 0.8rem;
  padding: 0.45rem 0;
  border-bottom: 1px solid #eef5f4;
}

.presurgical-row dt {
  color: #6f9a9d;
  font-size: 0.92rem;
}

.presurgical-row dd {
  margin: 0;
  overflow-wrap: anywhere;
  font-weight: 600;
}

.presurgical-alert {
  color: #b42318;
  font-weight: 800;
}

.presurgical-items {
  display: grid;
  gap: 0.5rem;
  margin: 0.8rem 0 0;
  padding: 0;
  list-style: none;
}

.presurgical-items li {
  display: grid;
  gap: 0.15rem;
  border-radius: 1rem;
  padding: 0.7rem 0.9rem;
  background: #f3f9f8;
  font-size: 0.92rem;
}

@media (max-width: 640px) {
  .presurgical-row {
    grid-template-columns: 1fr;
    gap: 0.15rem;
  }
}
</style>
