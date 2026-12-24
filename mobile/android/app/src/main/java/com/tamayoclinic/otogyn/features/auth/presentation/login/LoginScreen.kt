package com.tamayoclinic.otogyn.features.auth.presentation.login

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.tamayoclinic.otogyn.R
import com.tamayoclinic.otogyn.features.auth.domain.model.UserSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    onSignedIn: (UserSession) -> Unit,
    notice: String? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val autofillManager = LocalAutofillManager.current
    val currentOnSignedIn by rememberUpdatedState(onSignedIn)

    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            // Immediate dispatch: an effect is never taken from the channel and then dropped.
            withContext(Dispatchers.Main.immediate) {
                viewModel.effects.collect { effect ->
                    when (effect) {
                        is LoginEffect.SignedIn -> {
                            // Lets the password manager offer to save the credentials.
                            autofillManager?.commit()
                            currentOnSignedIn(effect.session)
                        }
                    }
                }
            }
        }
    }

    LoginContent(state = state, notice = notice, onIntent = viewModel::onIntent)
}

@Composable
private fun LoginContent(state: LoginState, notice: String?, onIntent: (LoginIntent) -> Unit) {
    val density = LocalDensity.current
    val keyboardVisible = WindowInsets.ime.getBottom(density) > 0
    val scrollState = rememberScrollState()
    val showStatusBarStrip by remember { derivedStateOf { scrollState.value > 0 } }
    val focusManager = LocalFocusManager.current
    val passwordFocusRequester = remember { FocusRequester() }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    val canSubmit = !state.isLoading && state.email.isNotBlank() && state.password.isNotEmpty()
    // Why the user is back here. A login attempt replaces it with its own result.
    val errorMessage = state.error ?: notice.takeUnless { state.isLoading }
    val hasError = errorMessage != null

    val headerTopPadding by animateDpAsState(
        targetValue = if (keyboardVisible) 12.dp else 28.dp,
        animationSpec = loginExpressiveSpring(),
        label = "loginHeaderTopPadding",
    )
    val headerBottomPadding by animateDpAsState(
        targetValue = if (keyboardVisible) 12.dp else 24.dp,
        animationSpec = loginExpressiveSpring(),
        label = "loginHeaderBottomPadding",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .navigationBarsPadding(),
        ) {
            LoginHeader(
                collapsed = keyboardVisible,
                topPadding = headerTopPadding,
                bottomPadding = headerBottomPadding,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(top = 24.dp, bottom = 32.dp),
            ) {
                Text(
                    text = "Iniciar sesión",
                    modifier = Modifier.semantics { heading() },
                    color = MaterialTheme.colorScheme.onBackground,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
                Spacer(modifier = Modifier.height(20.dp))
                LoginField(
                    label = "Correo",
                    value = state.email,
                    onValueChange = { onIntent(LoginIntent.EmailChanged(it)) },
                    modifier = Modifier
                        .semantics { contentType = ContentType.Username + ContentType.EmailAddress }
                        .testTag("login_email"),
                    enabled = !state.isLoading,
                    isError = hasError,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { passwordFocusRequester.requestFocus() },
                    ),
                )
                Spacer(modifier = Modifier.height(14.dp))
                LoginField(
                    label = "Contraseña",
                    value = state.password,
                    onValueChange = { onIntent(LoginIntent.PasswordChanged(it)) },
                    modifier = Modifier
                        .focusRequester(passwordFocusRequester)
                        .semantics { contentType = ContentType.Password }
                        .testTag("login_password"),
                    enabled = !state.isLoading,
                    isError = hasError,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (canSubmit) {
                                focusManager.clearFocus()
                                onIntent(LoginIntent.Submit)
                            }
                        },
                    ),
                    visualTransformation = loginPasswordVisualTransformation(passwordVisible),
                    trailingIcon = {
                        IconButton(
                            onClick = { passwordVisible = !passwordVisible },
                            modifier = Modifier.testTag("login_password_toggle"),
                            enabled = !state.isLoading,
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (passwordVisible) R.drawable.ic_visibility_off else R.drawable.ic_visibility,
                                ),
                                contentDescription = passwordToggleDescription(passwordVisible),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                )
                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    LoginError(message = errorMessage)
                }
                Spacer(modifier = Modifier.height(24.dp))
                LoginSubmitButton(
                    isLoading = state.isLoading,
                    isEnabled = canSubmit,
                    onClick = { onIntent(LoginIntent.Submit) },
                )
            }
        }
        if (showStatusBarStrip) {
            // Keeps the status bar readable once the header scrolls away (e.g. with the keyboard open).
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(MaterialTheme.colorScheme.background)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .align(Alignment.TopCenter),
            )
        }
    }
}

@Composable
private fun LoginHeader(
    collapsed: Boolean,
    topPadding: Dp,
    bottomPadding: Dp,
) {
    val headerShape = RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 112.dp)
            .clip(headerShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
    ) {
        Box(modifier = Modifier.matchParentSize().clearAndSetSemantics {}) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 64.dp, y = (-64).dp)
                    .size(184.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f), CircleShape),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 20.dp)
                    .size(74.dp)
                    .rotate(18f)
                    .background(
                        MaterialTheme.colorScheme.primary,
                        RoundedCornerShape(22.dp),
                    ),
            )
        }
        val density = LocalDensity.current
        val titleDensity = remember(density) {
            Density(
                density = density.density,
                fontScale = density.fontScale.coerceAtMost(TITLE_MAX_FONT_SCALE),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 24.dp, end = 112.dp, top = topPadding, bottom = bottomPadding),
        ) {
            CompositionLocalProvider(LocalDensity provides titleDensity) {
                Text(
                    text = "OtoGyn",
                    modifier = Modifier
                        .semantics { heading() }
                        .testTag("login_title"),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                )
            }
            AnimatedVisibility(
                visible = !collapsed,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
                label = "loginHeaderSubtitle",
            ) {
                Text(
                    text = "Tu consultorio al día",
                    modifier = Modifier.padding(top = 4.dp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

@Composable
private fun LoginField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    val colors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        disabledTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
        errorTextColor = MaterialTheme.colorScheme.onSurface,
        focusedContainerColor = containerColor,
        unfocusedContainerColor = containerColor,
        disabledContainerColor = containerColor,
        errorContainerColor = containerColor,
        cursorColor = MaterialTheme.colorScheme.primary,
        errorCursorColor = MaterialTheme.colorScheme.error,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
        disabledBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.20f),
        errorBorderColor = MaterialTheme.colorScheme.error,
        focusedLabelColor = MaterialTheme.colorScheme.primary,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        errorLabelColor = MaterialTheme.colorScheme.error,
    )
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        isError = isError,
        label = { Text(text = label) },
        trailingIcon = trailingIcon,
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        colors = colors,
    )
}

@Composable
private fun LoginError(message: String) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("login_error"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_error),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = message,
                modifier = Modifier
                    .weight(1f)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun LoginSubmitButton(
    isLoading: Boolean,
    isEnabled: Boolean,
    onClick: () -> Unit,
) {
    val cornerRadius by animateDpAsState(
        targetValue = if (isLoading) 16.dp else 26.dp,
        animationSpec = loginExpressiveSpring(),
        label = "loginSubmitCornerRadius",
    )
    val disabledContainer = if (isLoading) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    }
    val disabledContent = if (isLoading) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    }
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .semantics {
                if (isLoading) {
                    liveRegion = LiveRegionMode.Polite
                }
            }
            .testTag("login_submit"),
        enabled = isEnabled,
        shape = RoundedCornerShape(cornerRadius),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = disabledContainer,
            disabledContentColor = disabledContent,
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier
                    .size(20.dp)
                    .clearAndSetSemantics {},
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp,
            )
            Spacer(modifier = Modifier.width(10.dp))
        }
        Text(
            text = submitButtonTitle(isLoading),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        )
        if (!isLoading) {
            Spacer(modifier = Modifier.width(10.dp))
            Icon(
                painter = painterResource(R.drawable.ic_arrow_forward),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

// Caps title scaling so "OtoGyn" stays on one line on narrow phones without overlapping the square.
private const val TITLE_MAX_FONT_SCALE = 1.4f

// Material 3 Expressive theming and motion APIs are not public in the Material3 version
// resolved by the current Compose BOM, so the expressive motion is built with stable spring APIs.
private fun <T> loginExpressiveSpring() =
    spring<T>(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)

internal fun submitButtonTitle(isLoading: Boolean): String =
    if (isLoading) "Entrando" else "Entrar"

internal fun passwordToggleDescription(isVisible: Boolean): String =
    if (isVisible) "Ocultar contraseña" else "Mostrar contraseña"

internal fun loginPasswordVisualTransformation(isVisible: Boolean): VisualTransformation =
    if (isVisible) VisualTransformation.None else PasswordVisualTransformation()
