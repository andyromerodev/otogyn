package com.tamayoclinic.otogyn.features.forms.presentation.presurgical

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tamayoclinic.otogyn.core.designsystem.AppointmentStatusBadge
import com.tamayoclinic.otogyn.core.designsystem.OtoGynColors
import com.tamayoclinic.otogyn.core.designsystem.OtoGynTypography
import com.tamayoclinic.otogyn.core.mvi.CollectEffects
import com.tamayoclinic.otogyn.features.forms.domain.model.PresurgicalForm
import com.tamayoclinic.otogyn.features.forms.presentation.PRESURGICAL_FORM_PUBLIC_URL
import com.tamayoclinic.otogyn.features.forms.presentation.alertLabel
import com.tamayoclinic.otogyn.features.forms.presentation.formDateTime
import com.tamayoclinic.otogyn.features.forms.presentation.preevaluation.PagedFormList
import com.tamayoclinic.otogyn.features.forms.presentation.presurgicalAlertCount
import com.tamayoclinic.otogyn.features.forms.presentation.presurgicalStatusLabel
import com.tamayoclinic.otogyn.features.forms.presentation.presurgicalSubtitle

@Composable
fun PresurgicalListScreen(
    viewModel: PresurgicalListViewModel,
    onOpenDetail: (id: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(viewModel) { viewModel.onIntent(PresurgicalListIntent.Load) }

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is PresurgicalListEffect.OpenDetail -> onOpenDetail(effect.id)
            is PresurgicalListEffect.CopyLink ->
                viewModel.onIntent(PresurgicalListIntent.LinkCopied(copyToClipboard(context, effect.url)))
            is PresurgicalListEffect.Share -> openLink(context, effect.url)
        }
    }

    PagedFormList(
        list = state.list,
        searchLabel = "Nombre, DNI, teléfono o procedimiento...",
        emptyMessage = "No hay fichas para mostrar.",
        idOf = { it.id },
        onSearchChange = { viewModel.onIntent(PresurgicalListIntent.SearchChanged(it)) },
        onFilterSelected = { viewModel.onIntent(PresurgicalListIntent.FilterSelected(it)) },
        onRefresh = { viewModel.onIntent(PresurgicalListIntent.Refresh) },
        onRetry = { viewModel.onIntent(PresurgicalListIntent.Load) },
        onLoadMore = { viewModel.onIntent(PresurgicalListIntent.LoadMore) },
        modifier = modifier,
        header = {
            Text(
                text = presurgicalSubtitle(state.list.allTotal),
                color = OtoGynColors.TextSecondary,
                style = OtoGynTypography.body,
            )
            ShareCard(copyStatus = state.copyStatus, onIntent = viewModel::onIntent)
        },
        row = { form, shape, rowModifier ->
            PresurgicalRow(
                form = form,
                shape = shape,
                onClick = { viewModel.onIntent(PresurgicalListIntent.FormClicked(form.id)) },
                modifier = rowModifier,
            )
        },
    )
}

private fun copyToClipboard(context: Context, text: String): Boolean {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return false
    return try {
        clipboard.setPrimaryClip(ClipData.newPlainText("Formulario para el paciente", text))
        true
    } catch (_: SecurityException) {
        false
    }
}

/** Does nothing on a device with no app for web links. */
private fun openLink(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    } catch (_: ActivityNotFoundException) {
        // The link stays on screen and can be copied.
    }
}

@Composable
private fun ShareCard(copyStatus: CopyStatus, onIntent: (PresurgicalListIntent) -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = OtoGynColors.TonalSurface,
        contentColor = OtoGynColors.Text,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = "Formulario para el paciente", style = OtoGynTypography.rowTitle)
            Text(
                text = PRESURGICAL_FORM_PUBLIC_URL,
                color = OtoGynColors.TextSecondary,
                style = OtoGynTypography.rowSecondary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { onIntent(PresurgicalListIntent.CopyLinkClicked) }) {
                    Text(
                        when (copyStatus) {
                            CopyStatus.Idle -> "Copiar enlace"
                            CopyStatus.Copied -> "Enlace copiado"
                            CopyStatus.Failed -> "No se pudo copiar"
                        },
                    )
                }
                TextButton(onClick = { onIntent(PresurgicalListIntent.ShareClicked) }) {
                    Text("Enviar por WhatsApp")
                }
            }
        }
    }
}

@Composable
private fun PresurgicalRow(
    form: PresurgicalForm,
    shape: RoundedCornerShape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick),
        shape = shape,
        color = OtoGynColors.Card,
        contentColor = OtoGynColors.Text,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(text = form.fullName, style = OtoGynTypography.rowTitle)
            Text(
                text = "${form.proposedProcedure} · DNI/CE ${form.documentId}",
                color = OtoGynColors.TextSecondary,
                style = OtoGynTypography.rowSecondary,
            )
            Text(
                text = formDateTime(form.createdAt),
                color = OtoGynColors.TextSecondary,
                style = OtoGynTypography.rowSecondary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val alerts = presurgicalAlertCount(form.answers)
                if (alerts > 0) AppointmentStatusBadge(label = alertLabel(alerts), status = "cancelled")
                AppointmentStatusBadge(label = presurgicalStatusLabel(form.status), status = null)
            }
        }
    }
}
