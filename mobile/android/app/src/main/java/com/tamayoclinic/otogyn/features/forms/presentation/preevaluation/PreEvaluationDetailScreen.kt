package com.tamayoclinic.otogyn.features.forms.presentation.preevaluation

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tamayoclinic.otogyn.R
import com.tamayoclinic.otogyn.core.designsystem.DetailGroup
import com.tamayoclinic.otogyn.core.designsystem.DetailItem
import com.tamayoclinic.otogyn.core.designsystem.ErrorView
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeleton
import com.tamayoclinic.otogyn.core.designsystem.LoadingSkeletonVariant
import com.tamayoclinic.otogyn.core.designsystem.LoadingView
import com.tamayoclinic.otogyn.core.designsystem.OtoGynColors
import com.tamayoclinic.otogyn.core.designsystem.OtoGynTypography
import com.tamayoclinic.otogyn.core.designsystem.PickerDialog
import com.tamayoclinic.otogyn.core.designsystem.PrimaryButton
import com.tamayoclinic.otogyn.core.designsystem.ScreenTopBar
import com.tamayoclinic.otogyn.core.mvi.CollectEffects
import com.tamayoclinic.otogyn.features.forms.domain.model.FormAttachment
import com.tamayoclinic.otogyn.features.forms.domain.model.PreEvaluationForm
import com.tamayoclinic.otogyn.features.forms.presentation.aggravatingFactorLabels
import com.tamayoclinic.otogyn.features.forms.presentation.associatedSymptomLabels
import com.tamayoclinic.otogyn.features.forms.presentation.birthLabel
import com.tamayoclinic.otogyn.features.forms.presentation.cityLabel
import com.tamayoclinic.otogyn.features.forms.presentation.deletePreEvaluationMessage
import com.tamayoclinic.otogyn.features.forms.presentation.durationLabel
import com.tamayoclinic.otogyn.features.forms.presentation.formDateTimeLong
import com.tamayoclinic.otogyn.features.forms.presentation.mainReasonLabels
import com.tamayoclinic.otogyn.features.forms.presentation.patientWhatsAppUrl
import com.tamayoclinic.otogyn.features.forms.presentation.preEvaluationDetailStatusLabel
import com.tamayoclinic.otogyn.features.forms.presentation.symptomPatternLabel
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PreEvaluationDetailScreen(
    viewModel: PreEvaluationDetailViewModel,
    onChanged: (patientCreated: Boolean) -> Unit,
    onDeleted: () -> Unit,
    onOpenPatient: (patientId: String) -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val onIntent = viewModel::onIntent

    LaunchedEffect(viewModel) { viewModel.onIntent(PreEvaluationDetailIntent.Load) }

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is PreEvaluationDetailEffect.FormChanged -> onChanged(effect.patientCreated)
            PreEvaluationDetailEffect.Deleted -> onDeleted()
        }
    }

    // Leaving would cancel the change and the list would not hear about it.
    BackHandler(enabled = state.isBusy) {}

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenTopBar(
            title = "Pre-evaluación médica",
            icon = R.drawable.ic_arrow_back,
            iconContentDescription = "Volver",
            onIconClick = onBack,
            isEnabled = !state.isBusy,
        )
        val form = state.form
        val loadError = state.loadError
        when {
            loadError != null -> ErrorView(
                message = loadError,
                onRetry = { onIntent(PreEvaluationDetailIntent.Retry) },
            )
            form == null -> LoadingSkeleton(variant = LoadingSkeletonVariant.PatientDetail)
            else -> FormContent(form, state, onOpenPatient, onIntent)
        }
    }

    Dialogs(state, onIntent)
}

@Composable
private fun FormContent(
    form: PreEvaluationForm,
    state: PreEvaluationDetailState,
    onOpenPatient: (String) -> Unit,
    onIntent: (PreEvaluationDetailIntent) -> Unit,
) {
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = form.fullName,
            modifier = Modifier.semantics { heading() },
            color = OtoGynColors.Text,
            style = OtoGynTypography.sectionTitle,
        )
        Text(
            text = "Enviado el ${formDateTimeLong(form.createdAt)}",
            color = OtoGynColors.TextSecondary,
            style = OtoGynTypography.body,
        )
    }
    if (!form.understandsVirtualConditions) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = OtoGynColors.PendingSoft,
            contentColor = OtoGynColors.OnPendingSoft,
        ) {
            Text(
                text = "⚠️ Atención: El paciente indicó en el formulario que NO comprende las condiciones de " +
                    "la atención virtual. Se recomienda contactarlo antes de la cita para orientarle y " +
                    "confirmar si requiere consulta presencial.",
                modifier = Modifier.padding(14.dp),
                style = OtoGynTypography.body,
            )
        }
    }

    SectionTitle("1. Datos del paciente")
    DetailGroup(
        items = listOf(
            DetailItem("Nombres y apellidos", form.fullName),
            DetailItem("Fecha de nacimiento", birthLabel(form)),
            DetailItem("Ciudad y país", cityLabel(form)),
            DetailItem("Número de WhatsApp", form.phone),
            DetailItem("Correo electrónico", form.email ?: "No proporcionado"),
        ),
    )
    patientWhatsAppUrl(form.phone)?.let { url ->
        TextButton(onClick = { openChat(context, url) }) { Text("Abrir WhatsApp ↗") }
    }

    SectionTitle("2. Motivo de consulta")
    DetailGroup(
        items = listOf(
            DetailItem("¿Cuál es el motivo de su consulta?", form.complaintDescription ?: "—"),
            DetailItem("¿Desde cuándo presenta estas molestias?", durationLabel(form)),
            DetailItem("Antecedentes patológicos personales", form.medicalHistory ?: "Ninguno reportado."),
        ),
    )

    SectionTitle("3. Documentación médica y tratamientos previos")
    DetailGroup(
        items = listOf(
            DetailItem(
                "Tratamientos o exámenes previos indicados por el paciente",
                form.previousTreatmentsAndExams ?: "Ninguno reportado.",
            ),
        ),
    )
    Attachments(form.attachmentKeys, state.loadingAttachmentKey, onIntent)

    SectionTitle("4. Condiciones de atención y consentimiento")
    DetailGroup(
        items = listOf(
            DetailItem(
                "Comprende las condiciones de atención virtual",
                if (form.understandsVirtualConditions) "Sí, comprende" else "No comprende (Requiere orientación)",
                isAlert = !form.understandsVirtualConditions,
            ),
            DetailItem("Tratamiento de datos personales de salud", "Autorizado"),
        ),
    )

    if (form.mainReasons.isNotEmpty()) {
        SectionTitle("Detalles adicionales del protocolo anterior (Reflujo)")
        DetailGroup(
            items = listOfNotNull(
                DetailItem("Motivos catalogados", mainReasonLabels(form.mainReasons)),
                form.symptomPattern?.takeIf { it.isNotEmpty() }
                    ?.let { DetailItem("Patrón de síntomas", symptomPatternLabel(it)) },
                form.associatedSymptoms.takeIf { it.isNotEmpty() }
                    ?.let { DetailItem("Síntomas asociados", associatedSymptomLabels(it)) },
                form.aggravatingFactors.takeIf { it.isNotEmpty() }
                    ?.let { DetailItem("Factores que empeoran", aggravatingFactorLabels(it)) },
            ),
        )
    }

    Actions(form, state, onOpenPatient, onIntent)
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        modifier = Modifier.semantics { heading() },
        color = OtoGynColors.Text,
        style = OtoGynTypography.dayHeading,
    )
}

@Composable
private fun Attachments(
    keys: List<String>,
    loadingKey: String?,
    onIntent: (PreEvaluationDetailIntent) -> Unit,
) {
    Text(
        text = "Archivos adjuntos (exámenes, recetas, informes)",
        color = OtoGynColors.Primary,
        style = OtoGynTypography.detailLabel,
    )
    if (keys.isEmpty()) {
        Text(text = "No se adjuntaron archivos.", color = OtoGynColors.TextSecondary, style = OtoGynTypography.body)
    }
    keys.forEachIndexed { index, key ->
        Surface(
            onClick = { onIntent(PreEvaluationDetailIntent.AttachmentClicked(key)) },
            enabled = loadingKey == null,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            shape = RoundedCornerShape(18.dp),
            color = OtoGynColors.Card,
            contentColor = OtoGynColors.Text,
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Documento / Examen #${index + 1}", style = OtoGynTypography.rowTitle)
                    Text(
                        text = "Clic para abrir o descargar",
                        color = OtoGynColors.TextSecondary,
                        style = OtoGynTypography.rowSecondary,
                    )
                }
                Text(text = "Ver archivo ↗", color = OtoGynColors.Primary, style = OtoGynTypography.chip)
            }
        }
        if (loadingKey == key) LoadingView()
    }
}

@Composable
private fun Actions(
    form: PreEvaluationForm,
    state: PreEvaluationDetailState,
    onOpenPatient: (String) -> Unit,
    onIntent: (PreEvaluationDetailIntent) -> Unit,
) {
    Text(
        text = preEvaluationDetailStatusLabel(form.status),
        color = OtoGynColors.Primary,
        style = OtoGynTypography.chip,
    )
    val patientId = form.patientId
    if (patientId != null) {
        Text(text = "Vinculado a", color = OtoGynColors.Primary, style = OtoGynTypography.detailLabel)
        TextButton(onClick = { onOpenPatient(patientId) }, enabled = !state.isBusy) {
            Text(state.linkedPatientName ?: "—", style = OtoGynTypography.detailValue)
        }
    } else {
        Text(
            text = "Este formulario aún no está vinculado a ningún paciente.",
            color = OtoGynColors.TextSecondary,
            style = OtoGynTypography.body,
        )
        PrimaryButton(
            title = "Vincular a paciente existente",
            onClick = { onIntent(PreEvaluationDetailIntent.OpenPicker) },
            isEnabled = !state.isBusy,
        )
        TextButton(
            onClick = { onIntent(PreEvaluationDetailIntent.CreatePatientClicked) },
            enabled = !state.isBusy,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Crear paciente desde este formulario") }
    }
    TextButton(
        onClick = { onIntent(PreEvaluationDetailIntent.DeleteClicked) },
        enabled = !state.isBusy,
        modifier = Modifier.fillMaxWidth(),
    ) { Text("Eliminar pre-evaluación", color = OtoGynColors.Error) }
    if (state.isBusy) LoadingView()
    state.actionError?.let { Text(text = it, color = OtoGynColors.Error, style = OtoGynTypography.body) }
}

@Composable
private fun Dialogs(state: PreEvaluationDetailState, onIntent: (PreEvaluationDetailIntent) -> Unit) {
    state.picker?.let { picker ->
        PickerDialog(
            title = "Vincular a paciente existente",
            searchLabel = "Buscar por nombre...",
            search = picker.search,
            onSearchChange = { onIntent(PreEvaluationDetailIntent.PickerSearchChanged(it)) },
            isLoading = picker.isLoading,
            error = picker.error,
            emptyMessage = "No se encontraron pacientes.",
            options = picker.options,
            optionKey = { it.id },
            optionLabel = { it.fullName },
            onOptionSelected = { onIntent(PreEvaluationDetailIntent.PatientSelected(it)) },
            onRetry = { onIntent(PreEvaluationDetailIntent.PickerRetry) },
            onDismiss = { onIntent(PreEvaluationDetailIntent.PickerDismissed) },
        )
    }
    state.confirmation?.let { confirmation ->
        val isDelete = confirmation == FormConfirmation.Delete
        AlertDialog(
            onDismissRequest = { onIntent(PreEvaluationDetailIntent.ConfirmationDismissed) },
            title = { Text(if (isDelete) "¿Eliminar paciente de pre-evaluación?" else "Crear paciente") },
            text = {
                Text(
                    if (isDelete) {
                        deletePreEvaluationMessage(state.form?.fullName ?: "este paciente")
                    } else {
                        "Se creará un nuevo paciente con el nombre, fecha de nacimiento, teléfono y email " +
                            "de este formulario. ¿Deseas continuar?"
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = { onIntent(PreEvaluationDetailIntent.Confirmed) }) {
                    Text(if (isDelete) "Eliminar" else "Crear paciente")
                }
            },
            dismissButton = {
                TextButton(onClick = { onIntent(PreEvaluationDetailIntent.ConfirmationDismissed) }) {
                    Text("Cancelar")
                }
            },
        )
    }
    state.attachment?.let { attachment ->
        AttachmentViewer(attachment) { onIntent(PreEvaluationDetailIntent.AttachmentClosed) }
    }
}

/** Does nothing on a device with no app for web links. */
private fun openChat(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    } catch (_: ActivityNotFoundException) {
        // The number stays on screen.
    }
}

private const val MAX_IMAGE_SIDE = 2048
private const val PDF_PAGE_WIDTH = 1240

/** Shows an image or a PDF full screen, inside the app. */
@Composable
private fun AttachmentViewer(attachment: FormAttachment, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(OtoGynColors.Background)
                .safeDrawingPadding(),
        ) {
            TextButton(onClick = onClose, modifier = Modifier.align(Alignment.End)) { Text("Cerrar") }
            if (attachment.contentType.startsWith("application/pdf")) {
                PdfPages(attachment.bytes)
            } else {
                AttachmentImage(attachment.bytes)
            }
        }
    }
}

private class Rendered<T>(val value: T?)

/** The image is decoded from memory and never written to the device. */
@Composable
private fun AttachmentImage(bytes: ByteArray) {
    val image by produceState<Rendered<Bitmap>?>(null, bytes) {
        value = Rendered(withContext(Dispatchers.Default) { decodeImage(bytes) })
    }
    val result = image
    when {
        result == null -> LoadingView()
        result.value == null -> Unreadable()
        else -> Image(
            bitmap = result.value.asImageBitmap(),
            contentDescription = "Archivo adjunto",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
        )
    }
}

private fun decodeImage(bytes: ByteArray): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > MAX_IMAGE_SIDE) sample *= 2
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
}

/**
 * The platform renderer only reads files. The file lives in the app's private cache and is unlinked
 * as soon as it is open, so nothing is left behind even if the process dies.
 */
private class PdfDocument private constructor(private val renderer: PdfRenderer) {
    private var isClosed = false

    val pageCount: Int = renderer.pageCount

    // The renderer allows one open page at a time and must not be closed under one.
    @Synchronized
    fun render(index: Int): Bitmap? {
        if (isClosed) return null
        return renderer.openPage(index).use { page ->
            val height = (PDF_PAGE_WIDTH.toLong() * page.height / page.width).toInt().coerceAtLeast(1)
            Bitmap.createBitmap(PDF_PAGE_WIDTH, height, Bitmap.Config.ARGB_8888).also {
                it.eraseColor(AndroidColor.WHITE)
                page.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            }
        }
    }

    @Synchronized
    fun close() {
        if (isClosed) return
        isClosed = true
        renderer.close()
    }

    companion object {
        fun open(directory: File, bytes: ByteArray): PdfDocument? {
            var file: File? = null
            return try {
                file = File.createTempFile("attachment", ".pdf", directory)
                file.writeBytes(bytes)
                val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                try {
                    PdfDocument(PdfRenderer(descriptor))
                } catch (error: Exception) {
                    descriptor.close()
                    throw error
                }
            } catch (_: IOException) {
                null
            } catch (_: SecurityException) {
                // A password protected document.
                null
            } finally {
                file?.delete()
            }
        }
    }
}

@Composable
private fun PdfPages(bytes: ByteArray) {
    val directory = LocalContext.current.cacheDir
    val holder = remember(bytes) { arrayOfNulls<PdfDocument>(1) }
    val document by produceState<Rendered<PdfDocument>?>(null, bytes) {
        value = withContext(Dispatchers.IO) { Rendered(PdfDocument.open(directory, bytes).also { holder[0] = it }) }
    }
    DisposableEffect(bytes) { onDispose { holder[0]?.close() } }

    val result = document
    when {
        result == null -> LoadingView()
        result.value == null -> Unreadable()
        else -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(result.value.pageCount) { index -> PdfPage(result.value, index) }
        }
    }
}

@Composable
private fun PdfPage(document: PdfDocument, index: Int) {
    val page by produceState<Bitmap?>(null, document, index) {
        value = withContext(Dispatchers.IO) { document.render(index) }
    }
    val bitmap = page
    if (bitmap == null) {
        LoadingView()
    } else {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Página ${index + 1}",
            modifier = Modifier.fillMaxWidth(),
            contentScale = ContentScale.FillWidth,
        )
    }
}

@Composable
private fun Unreadable() {
    ErrorView(message = "No se puede mostrar este archivo.")
}
