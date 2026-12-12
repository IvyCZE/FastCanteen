package yt.ivy.fastcanteen.ui.login

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import yt.ivy.fastcanteen.R
import yt.ivy.fastcanteen.data.AppLanguage
import yt.ivy.fastcanteen.data.CanteenRepository
import yt.ivy.fastcanteen.ui.UiText
import yt.ivy.fastcanteen.ui.asString
import yt.ivy.fastcanteen.ui.toUiText

data class LoginState(val loading: Boolean = false, val error: UiText? = null)

class LoginViewModel(private val repository: CanteenRepository) : ViewModel() {
    private val _state = MutableStateFlow(LoginState())
    val state: StateFlow<LoginState> = _state.asStateFlow()

    fun signIn(address: String, username: String, password: String) {
        if (_state.value.loading) return
        _state.value = LoginState(loading = true)
        viewModelScope.launch {
            try {
                repository.signIn(address, username, password)
                _state.value = LoginState()
            } catch (e: Exception) {
                _state.value = LoginState(error = e.toUiText())
            }
        }
    }
}

private val FieldShape = RoundedCornerShape(16.dp)
private val PanelShape = RoundedCornerShape(24.dp)

// Dark themes get a dark gray page instead of black, with a slightly lighter panel and darker fields.
private val DarkPage = Color(0xFF141312)

private class LoginPalette(val panel: Color, val field: Color, val ink: Color, val error: Color)

private val DarkPalette = LoginPalette(
    panel = Color(0xFF1C1B1A),
    field = Color(0xFF141312),
    ink = Color(0xFFF2EFEC),
    error = Color(0xFFF2B8B5),
)

private val LocalLoginPalette = staticCompositionLocalOf { DarkPalette }

@Composable
private fun loginPalette(dark: Boolean): LoginPalette {
    if (dark) return DarkPalette
    val colors = MaterialTheme.colorScheme
    return LoginPalette(panel = colors.surfaceContainerHigh, field = colors.surfaceContainerLowest, ink = colors.onSurface, error = colors.error)
}

// Kept free above and below the content, where the top bar and the footer sit, so the content is centered on the page.
private val PageEdge = 96.dp

private const val STEP_WELCOME = 0
private const val STEP_FORM = 1

private const val AUTHOR_URL = "https://ivy.yt"
internal const val PRIVACY_URL = "https://storage.ivy.yt/fastcanteen/privacypolicy"

@Composable
fun LoginScreen(
    state: LoginState,
    onLanguage: (AppLanguage) -> Unit,
    onSignIn: (address: String, username: String, password: String) -> Unit,
) {
    var step by rememberSaveable { mutableIntStateOf(STEP_WELCOME) }
    var address by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    // Deliberately not saveable: the password must not end up in saved instance state.
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }

    val canSubmit = address.isNotBlank() && username.isNotBlank() && password.isNotEmpty() && !state.loading
    val submit = { if (canSubmit) onSignIn(address, username, password) }
    val background = MaterialTheme.colorScheme.background
    val dark = background.luminance() < 0.5f
    val page = if (dark) DarkPage else background
    val ink = MaterialTheme.colorScheme.onBackground
    val palette = loginPalette(dark)

    BackHandler(enabled = step == STEP_FORM) { step = STEP_WELCOME }

    LightStatusBarIcons(dark && step == STEP_FORM)

    CompositionLocalProvider(LocalLoginPalette provides palette) {
        Surface(color = page, contentColor = ink, modifier = Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .widthIn(max = 480.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = PageEdge)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (step == STEP_WELCOME) {
                            Image(painterResource(R.drawable.ic_logo), contentDescription = null, modifier = Modifier.size(220.dp))
                            Spacer(Modifier.height(24.dp))
                            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displaySmall)
                            Spacer(Modifier.height(8.dp))
                            Text(stringResource(R.string.login_tagline), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(32.dp))
                            Button(
                                onClick = { step = STEP_FORM },
                                shape = FieldShape,
                                colors = ButtonDefaults.buttonColors(containerColor = ink, contentColor = page),
                                modifier = Modifier.fillMaxWidth().height(56.dp),
                            ) {
                                Text(stringResource(R.string.login_button), style = MaterialTheme.typography.titleMedium)
                            }
                        } else {
                            CompositionLocalProvider(LocalContentColor provides palette.ink) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().clip(PanelShape).background(palette.panel).padding(24.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(stringResource(R.string.login_url_title), style = MaterialTheme.typography.titleLarge)
                                    Text(stringResource(R.string.login_url_text), style = MaterialTheme.typography.bodyMedium)
                                    LoginTextField(
                                        value = address,
                                        onValueChange = { address = it },
                                        placeholder = stringResource(R.string.login_address_hint),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(stringResource(R.string.login_username), style = MaterialTheme.typography.titleLarge)
                                    LoginTextField(
                                        value = username,
                                        onValueChange = { username = it },
                                        placeholder = stringResource(R.string.login_username_hint),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(stringResource(R.string.login_password), style = MaterialTheme.typography.titleLarge)
                                    LoginTextField(
                                        value = password,
                                        onValueChange = { password = it },
                                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = { submit() }),
                                        trailing = {
                                            if (state.loading) {
                                                CircularProgressIndicator(Modifier.padding(end = 12.dp).size(24.dp), color = palette.ink, strokeWidth = 2.dp)
                                            } else {
                                                ArrowButton(stringResource(R.string.login_button), canSubmit) { submit() }
                                            }
                                        },
                                    )
                                    Text(
                                        stringResource(if (showPassword) R.string.hide_password else R.string.show_password),
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier
                                            .align(Alignment.End)
                                            .clip(MaterialTheme.shapes.extraSmall)
                                            .clickable(role = Role.Switch) { showPassword = !showPassword }
                                            .padding(horizontal = 4.dp, vertical = 6.dp),
                                    )
                                    state.error?.let { Text(it.asString(), color = palette.error, style = MaterialTheme.typography.bodyMedium) }
                                }
                            }
                        }
                    }

                    LoginFooter(onLanguage, Modifier.align(Alignment.BottomCenter))
                }
                if (step == STEP_FORM) {
                    // Fills the width and the status bar area, in the panel color so it reads lighter than the dark page.
                    Row(
                        Modifier.align(Alignment.TopCenter).fillMaxWidth().background(palette.panel).statusBarsPadding()
                            .padding(start = 24.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineLarge,
                            color = palette.ink,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { step = STEP_WELCOME }) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.back),
                                tint = palette.ink,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** The dark theme's top bar is dark, so the status bar icons must be light while it is shown. */
@Composable
private fun LightStatusBarIcons(enabled: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    DisposableEffect(enabled) {
        var context = view.context
        while (context is android.content.ContextWrapper && context !is android.app.Activity) context = context.baseContext
        val window = (context as? android.app.Activity)?.window ?: return@DisposableEffect onDispose {}
        val controller = WindowCompat.getInsetsController(window, view)
        val previous = controller.isAppearanceLightStatusBars
        if (enabled) controller.isAppearanceLightStatusBars = false
        onDispose { controller.isAppearanceLightStatusBars = previous }
    }
}

@Composable
private fun LoginTextField(
    value: String,
    onValueChange: (String) -> Unit,
    keyboardOptions: KeyboardOptions,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
) {
    val palette = LocalLoginPalette.current
    val hint = palette.ink.copy(alpha = 0.6f)
    TextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = if (placeholder != null) ({ Text(placeholder) }) else null,
        trailingIcon = trailing,
        singleLine = true,
        shape = FieldShape,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = palette.field,
            unfocusedContainerColor = palette.field,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            focusedTextColor = palette.ink,
            unfocusedTextColor = palette.ink,
            cursorColor = palette.ink,
            focusedPlaceholderColor = hint,
            unfocusedPlaceholderColor = hint,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun ArrowButton(description: String, enabled: Boolean, onClick: () -> Unit) {
    val ink = LocalLoginPalette.current.ink
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(
            Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = description,
            tint = if (enabled) ink else ink.copy(alpha = 0.38f),
            modifier = Modifier.size(32.dp),
        )
    }
}

@Composable
private fun LoginFooter(onLanguage: (AppLanguage) -> Unit, modifier: Modifier) {
    val uriHandler = LocalUriHandler.current
    val open = { url: String -> runCatching { uriHandler.openUri(url) } }
    val english = LocalConfiguration.current.locales[0].language == "en"
    val small = MaterialTheme.typography.bodySmall
    Column(modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.login_created_by), style = MaterialTheme.typography.bodyLarge)
            FooterLink("ivy.yt", MaterialTheme.typography.bodyLarge, underlined = true) { open(AUTHOR_URL) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            FooterLink(stringResource(R.string.login_privacy_policy), small, underlined = false) { open(PRIVACY_URL) }
            Text("•", style = small, modifier = Modifier.padding(horizontal = 8.dp))
            LanguageSwitch(english, onLanguage)
        }
    }
}

/** One text button for both languages: the active one is underlined, and a tap switches to the other. */
@Composable
private fun LanguageSwitch(english: Boolean, onLanguage: (AppLanguage) -> Unit) {
    val czech = stringResource(R.string.login_language_czech)
    val englishName = stringResource(R.string.login_language_english)
    val label = buildAnnotatedString {
        withStyle(SpanStyle(textDecoration = if (english) TextDecoration.None else TextDecoration.Underline)) { append(czech) }
        append(" / ")
        withStyle(SpanStyle(textDecoration = if (english) TextDecoration.Underline else TextDecoration.None)) { append(englishName) }
    }
    Text(
        label,
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .toggleable(value = english, role = Role.Switch) { checked ->
                onLanguage(if (checked) AppLanguage.ENGLISH else AppLanguage.CZECH)
            }
            .padding(horizontal = 4.dp, vertical = 8.dp),
    )
}

@Composable
private fun FooterLink(text: String, style: TextStyle, underlined: Boolean, onClick: () -> Unit) {
    Text(
        text,
        style = style,
        textDecoration = if (underlined) TextDecoration.Underline else null,
        modifier = Modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 8.dp),
    )
}
