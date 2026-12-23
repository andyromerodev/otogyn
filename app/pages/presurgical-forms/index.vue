<script setup lang="ts">
import type { PresurgicalForm } from '../../../src/domain/entities/presurgical-form'
import type { PresurgicalFormListPageResult } from '../../../src/domain/repositories/presurgical-form-repository'
import {
  PRESURGICAL_FORM_PUBLIC_URL,
  presurgicalAlertCount,
  presurgicalStatusLabel,
  presurgicalWhatsAppShareUrl,
} from '../../../src/presentation/presurgical-form-labels'

definePageMeta({
  middleware: 'auth',
})

const filters = [
  { key: 'all', label: 'Todas' },
  { key: 'pending_review', label: 'Pendientes' },
  { key: 'reviewed', label: 'Revisadas' },
] as const

const search = ref('')
const filter = ref<(typeof filters)[number]['key']>('all')
const page = ref(1)

const query = computed(() => ({
  search: search.value.trim() || undefined,
  filter: filter.value,
  page: page.value,
  pageSize: 10,
}))

const { data, pending, error } = await useFetch<PresurgicalFormListPageResult>('/api/presurgical-forms', {
  query,
  watch: [query],
  server: false,
  default: () => ({ items: [], total: 0, allTotal: 0, page: 1, pageSize: 10, totalPages: 1 }),
})

watch([search, filter], () => {
  page.value = 1
})

const subtitle = computed(() => {
  const total = data.value?.allTotal ?? 0
  return total === 1 ? '1 ficha recibida' : `${total} fichas recibidas`
})

const copied = ref<'idle' | 'copied' | 'error'>('idle')
const whatsappShareUrl = presurgicalWhatsAppShareUrl()

const copyFormLink = async () => {
  try {
    await navigator.clipboard.writeText(PRESURGICAL_FORM_PUBLIC_URL)
    copied.value = 'copied'
  } catch {
    copied.value = 'error'
  }
  setTimeout(() => {
    copied.value = 'idle'
  }, 2500)
}

const alerts = (form: PresurgicalForm) => presurgicalAlertCount(form.answers)

const formatDate = (value: Date | string) =>
  new Date(value).toLocaleString('es-PE', { dateStyle: 'medium', timeStyle: 'short' })
</script>

<template>
  <div class="presurgical-page">
    <header class="presurgical-header">
      <div>
        <h1 class="presurgical-title">Fichas prequirúrgicas</h1>
        <p class="presurgical-subtitle">{{ subtitle }}</p>
      </div>
    </header>

    <section class="presurgical-share" aria-label="Compartir el formulario con el paciente">
      <div>
        <strong>Formulario para el paciente</strong>
        <span class="presurgical-meta">{{ PRESURGICAL_FORM_PUBLIC_URL }}</span>
      </div>
      <div class="presurgical-share-actions">
        <button type="button" class="presurgical-chip" @click="copyFormLink">
          <ClientOnly>
            {{ copied === 'copied' ? 'Enlace copiado' : copied === 'error' ? 'No se pudo copiar' : 'Copiar enlace' }}
            <template #fallback>Copiar enlace</template>
          </ClientOnly>
        </button>
        <a
          :href="whatsappShareUrl"
          target="_blank"
          rel="noopener noreferrer"
          class="presurgical-chip presurgical-chip-active"
        >
          Enviar por WhatsApp
        </a>
      </div>
    </section>

    <input
      v-model="search"
      type="search"
      class="presurgical-search"
      placeholder="Nombre, DNI, teléfono o procedimiento..."
    >

    <div class="presurgical-chips">
      <button
        v-for="chip in filters"
        :key="chip.key"
        type="button"
        class="presurgical-chip"
        :class="{ 'presurgical-chip-active': filter === chip.key }"
        :aria-pressed="filter === chip.key"
        @click="filter = chip.key"
      >
        {{ chip.label }}
      </button>
    </div>

    <p v-if="error" class="presurgical-message">No se pudieron cargar las fichas.</p>

    <section class="presurgical-card">
      <p v-if="pending" class="presurgical-state">Cargando fichas...</p>
      <p v-else-if="!data?.items.length" class="presurgical-state">No hay fichas para mostrar.</p>
      <ul v-else class="presurgical-list">
        <li v-for="form in data.items" :key="form.id">
          <NuxtLink :to="`/presurgical-forms/${form.id}`" class="presurgical-item">
            <div>
              <strong>{{ form.fullName }}</strong>
              <span class="presurgical-meta">{{ form.proposedProcedure }} · DNI/CE {{ form.documentId }}</span>
              <span class="presurgical-meta">{{ formatDate(form.createdAt) }}</span>
            </div>
            <div class="presurgical-badges">
              <span v-if="alerts(form)" class="presurgical-badge presurgical-badge-alert">
                {{ alerts(form) }} {{ alerts(form) === 1 ? 'alerta' : 'alertas' }}
              </span>
              <span
                class="presurgical-badge"
                :class="{ 'presurgical-badge-pending': form.status === 'pending_review' }"
              >
                {{ presurgicalStatusLabel(form.status) }}
              </span>
            </div>
          </NuxtLink>
        </li>
      </ul>
    </section>

    <div v-if="(data?.totalPages ?? 1) > 1" class="presurgical-pagination">
      <button type="button" class="presurgical-chip" :disabled="page <= 1" @click="page -= 1">Anterior</button>
      <span class="presurgical-meta">Página {{ data?.page }} de {{ data?.totalPages }}</span>
      <button
        type="button"
        class="presurgical-chip"
        :disabled="page >= (data?.totalPages ?? 1)"
        @click="page += 1"
      >
        Siguiente
      </button>
    </div>
  </div>
</template>

<style scoped>
.presurgical-page {
  display: grid;
  gap: 1.1rem;
  padding-bottom: calc(4.45rem + 5.75rem + 1.5rem + env(safe-area-inset-bottom));
}

.presurgical-title {
  margin: 0;
  color: #1f5f63;
  font-size: 2.2rem;
  font-weight: 800;
}

.presurgical-subtitle,
.presurgical-meta,
.presurgical-state {
  color: #6f9a9d;
  font-size: 0.95rem;
}

.presurgical-meta {
  display: block;
}

.presurgical-share {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 0.9rem;
  border: 1px solid #cfe4e1;
  border-radius: 1.4rem;
  padding: 1rem 1.2rem;
  background: rgba(255, 255, 255, 0.96);
  color: #1f5f63;
}

.presurgical-share-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 0.6rem;
}

.presurgical-share a.presurgical-chip {
  text-decoration: none;
}

.presurgical-search {
  min-height: 3.4rem;
  border: 1px solid #cfe4e1;
  border-radius: 999px;
  padding: 0 1.2rem;
  background: rgba(255, 255, 255, 0.96);
  font-size: 1rem;
}

.presurgical-chips {
  display: flex;
  gap: 0.6rem;
  overflow-x: auto;
}

.presurgical-chip {
  border: 1px solid #cfe4e1;
  border-radius: 999px;
  padding: 0.7rem 1.1rem;
  background: rgba(255, 255, 255, 0.96);
  color: #1f5f63;
  font-weight: 700;
  white-space: nowrap;
}

.presurgical-chip:disabled {
  opacity: 0.45;
}

.presurgical-chip-active {
  background: #1f5f63;
  color: #fff;
}

.presurgical-card {
  border: 1px solid #cfe4e1;
  border-radius: 1.6rem;
  background: rgba(255, 255, 255, 0.96);
  overflow: hidden;
}

.presurgical-state {
  padding: 2rem 1.2rem;
  text-align: center;
}

.presurgical-message {
  color: #b42318;
}

.presurgical-list {
  margin: 0;
  padding: 0;
  list-style: none;
}

.presurgical-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  padding: 1rem 1.2rem;
  border-bottom: 1px solid #e6f1ef;
  color: #1f5f63;
  text-decoration: none;
}

.presurgical-badges {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 0.35rem;
}

.presurgical-badge {
  border-radius: 999px;
  padding: 0.25rem 0.7rem;
  background: #e6f1ef;
  color: #1f5f63;
  font-size: 0.8rem;
  font-weight: 700;
  white-space: nowrap;
}

.presurgical-badge-pending {
  background: #fff4d6;
  color: #8a5a00;
}

.presurgical-badge-alert {
  background: #fde4e1;
  color: #b42318;
}

.presurgical-pagination {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
}
</style>
