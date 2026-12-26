package com.tamayoclinic.otogyn.features.account.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.tamayoclinic.otogyn.R
import com.tamayoclinic.otogyn.core.designsystem.InitialsAvatar
import com.tamayoclinic.otogyn.core.designsystem.InitialsAvatarTone
import com.tamayoclinic.otogyn.core.designsystem.LoadingView
import com.tamayoclinic.otogyn.core.designsystem.OtoGynColors
import com.tamayoclinic.otogyn.core.designsystem.OtoGynTypography
import com.tamayoclinic.otogyn.core.designsystem.SoftStarShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun AccountScreen(viewModel: AccountViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    AccountContent(state = state, onIntent = viewModel::onIntent)
}

/**
 * Must stay composed for as long as the user is signed in: a sign out started on the account tab
 * has to finish even if the user moves to another one.
 */
@Composable
fun AccountEffects(
    viewModel: AccountViewModel,
    onSignedOut: () -> Unit,
    onOpenFinances: () -> Unit,
    onOpenForms: () -> Unit,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnSignedOut by rememberUpdatedState(onSignedOut)
    val currentOnOpenFinances by rememberUpdatedState(onOpenFinances)
    val currentOnOpenForms by rememberUpdatedState(onOpenForms)

    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            // Immediate dispatch: an effect is never taken from the channel and then dropped.
            withContext(Dispatchers.Main.immediate) {
                viewModel.effects.collect { effect ->
                    when (effect) {
                        AccountEffect.SignedOut -> currentOnSignedOut()
                        AccountEffect.OpenFinances -> currentOnOpenFinances()
                        AccountEffect.OpenForms -> currentOnOpenForms()
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountContent(state: AccountState, onIntent: (AccountIntent) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AccountHero(name = state.name, email = state.email, roleLabel = state.roleLabel)
        if (state.showsFinances) {
            SectionButton(
                title = "Finanzas",
                isEnabled = !state.isSigningOut,
                onClick = { onIntent(AccountIntent.OpenFinances) },
            )
        }
        SectionButton(
            title = "Formularios",
            isEnabled = !state.isSigningOut,
            onClick = { onIntent(AccountIntent.OpenForms) },
        )
        SignOutButton(
            isEnabled = !state.isSigningOut,
            onClick = { onIntent(AccountIntent.SignOut) },
        )
        if (state.isSigningOut) LoadingView()
    }
}

@Composable
private fun AccountHero(name: String, email: String, roleLabel: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 44.dp, topEnd = 44.dp, bottomEnd = 44.dp, bottomStart = 12.dp))
            .background(OtoGynColors.Primary),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 24.dp, y = (-28).dp)
                .size(170.dp)
                .background(Color.White.copy(alpha = 0.12f), SoftStarShape())
                .clearAndSetSemantics {},
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            InitialsAvatar(
                name = name,
                size = 96.dp,
                cornerRadius = 28.dp,
                tone = InitialsAvatarTone.Teal,
                textStyle = OtoGynTypography.avatarInitialsLarge,
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = name,
                    color = Color.White,
                    style = OtoGynTypography.heroName,
                )
                Text(
                    text = email,
                    color = OtoGynColors.PrimarySoft,
                    style = OtoGynTypography.heroEmail,
                )
            }
            Surface(
                color = OtoGynColors.PrimarySoft,
                contentColor = OtoGynColors.OnPrimaryContainer,
                shape = CircleShape,
            ) {
                Text(
                    text = roleLabel,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    style = OtoGynTypography.chip.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@Composable
private fun SectionButton(title: String, isEnabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = isEnabled,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp),
        shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = OtoGynColors.TonalSurface,
            contentColor = OtoGynColors.Primary,
            disabledContainerColor = OtoGynColors.TonalSurface.copy(alpha = 0.6f),
            disabledContentColor = OtoGynColors.Primary.copy(alpha = 0.5f),
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
    ) {
        Text(text = title, style = OtoGynTypography.buttonLabel)
    }
}

@Composable
private fun SignOutButton(isEnabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = isEnabled,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp),
        shape = RoundedCornerShape(24.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = OtoGynColors.UrgentSoft,
            contentColor = OtoGynColors.Error,
            disabledContainerColor = OtoGynColors.UrgentSoft.copy(alpha = 0.6f),
            disabledContentColor = OtoGynColors.Error.copy(alpha = 0.5f),
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_logout),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Cerrar sesión",
            style = OtoGynTypography.buttonLabel,
        )
    }
}
