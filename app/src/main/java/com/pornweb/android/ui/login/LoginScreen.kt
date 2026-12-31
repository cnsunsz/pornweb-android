package com.pornweb.android.ui.login

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.pornweb.android.PornWebApp
import com.pornweb.android.data.LoginRequest
import com.pornweb.android.data.RegisterRequest
import com.pornweb.android.ui.components.BrandLogo
import com.pornweb.android.ui.i18n.LocalAppStrings
import com.pornweb.android.ui.theme.LiquidGlassButton
import com.pornweb.android.ui.theme.LiquidGlassSegmentedControl
import com.pornweb.android.ui.theme.LiquidGlassTextField
import com.pornweb.android.ui.theme.PwAccent
import com.pornweb.android.ui.theme.PwDanger
import com.pornweb.android.ui.theme.PwMuted
import com.pornweb.android.ui.theme.liquidGlass
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    registerMode: Boolean,
    onLoggedIn: () -> Unit,
    onToggleRegister: () -> Unit,
    onChangeServer: () -> Unit
) {
    val app = LocalContext.current.applicationContext as PornWebApp
    val container = app.container
    val s = LocalAppStrings.current
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var inviteCode by remember { mutableStateOf("") }
    var inviteVisible by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val bgHaze = remember { HazeState() }

    val cardAlpha = remember { Animatable(0f) }
    val cardOffsetY = remember { Animatable(18f) }
    LaunchedEffect(Unit) {
        launch {
            cardAlpha.animateTo(
                1f,
                animationSpec = tween(550, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
            )
        }
        launch {
            cardOffsetY.animateTo(
                0f,
                animationSpec = tween(550, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
            )
        }
    }

    fun submit() {
        if (username.isBlank() || password.isBlank()) {
            error = s.enterUsernamePassword
            return
        }
        if (registerMode && email.isBlank()) {
            error = s.enterEmail
            return
        }
        val normalizedInvite = container.normalizeInviteCode(inviteCode).takeIf { it.isNotBlank() }
        if (password.length < 6 && registerMode) {
            error = s.passwordMin6Error
            return
        }
        scope.launch {
            busy = true
            error = null
            try {
                val resp = if (registerMode) {
                    container.api.register(
                        RegisterRequest(
                            username = username.trim(),
                            email = email.trim(),
                            password = password,
                            inviteCode = normalizedInvite
                        )
                    )
                } else {
                    container.api.login(LoginRequest(username.trim(), password))
                }
                val token = resp.accessToken
                if (token.isNullOrBlank()) {
                    error = s.serverNoToken
                } else {
                    container.tokenStore.token = token
                    container.tokenStore.user = resp.user
                    container.serverStore.connected = true
                    try {
                        container.refreshCurrentUser()
                    } catch (_: Exception) {
                    }
                    onLoggedIn()
                }
            } catch (e: Exception) {
                error = container.parseError(e)
            } finally {
                busy = false
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Luminous refractive orbs behind the frosted glass card
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = bgHaze)
        ) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        PwAccent.copy(alpha = 0.30f),
                        PwAccent.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.22f, h * 0.26f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.22f, h * 0.26f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF3B82F6).copy(alpha = 0.26f),
                        Color(0xFF6366F1).copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.82f, h * 0.72f),
                    radius = w * 0.70f
                ),
                radius = w * 0.70f,
                center = Offset(w * 0.82f, h * 0.72f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(cardAlpha.value)
                    .offset(y = cardOffsetY.value.dp)
                    .liquidGlass(
                        shape = RoundedCornerShape(28.dp),
                        hazeState = bgHaze,
                        blurRadius = 32.dp,
                        tint = Color(0xFF131826),
                        tintAlpha = 0.56f,
                        borderWidth = 1.dp,
                        elevation = 24.dp
                    )
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BrandLogo(size = 40.dp, breathe = true)
                Text(
                    if (registerMode) s.registerSubtitle else s.loginSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = PwMuted,
                    modifier = Modifier.padding(top = 12.dp)
                )
                Spacer(Modifier.height(18.dp))

                // Sliding Liquid Glass Login / Register Tab Switcher
                LiquidGlassSegmentedControl(
                    options = listOf(false to s.loginTab, true to s.registerTab),
                    selected = registerMode,
                    onSelect = { wantRegister ->
                        if (wantRegister != registerMode) onToggleRegister()
                    }
                )

                Spacer(Modifier.height(20.dp))
                LiquidGlassTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = s.usernameLabel,
                    enabled = !busy
                )
                if (registerMode) {
                    Spacer(Modifier.height(10.dp))
                    LiquidGlassTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = s.emailLabel,
                        enabled = !busy,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                    )
                    Spacer(Modifier.height(10.dp))
                    LiquidGlassTextField(
                        value = inviteCode,
                        onValueChange = { inviteCode = it },
                        label = s.inviteCodeOptionalLabel,
                        enabled = !busy,
                        visualTransformation = if (inviteVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = { inviteVisible = !inviteVisible }) {
                                Icon(
                                    imageVector = if (inviteVisible) {
                                        Icons.Filled.VisibilityOff
                                    } else {
                                        Icons.Filled.Visibility
                                    },
                                    contentDescription = null,
                                    tint = PwMuted
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                    )
                    Text(
                        s.inviteCodeHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = PwMuted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 5.dp, start = 4.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
                LiquidGlassTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = s.passwordLabel,
                    enabled = !busy,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
                Spacer(Modifier.height(20.dp))
                LiquidGlassButton(
                    onClick = { submit() },
                    enabled = !busy,
                    height = 48.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (busy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(
                            if (registerMode) s.registerAndLoginBtn else s.loginBtn,
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onChangeServer, enabled = !busy) {
                    Text(s.reconnectServer, color = PwMuted)
                }
                if (error != null) {
                    Text(
                        error!!,
                        color = PwDanger,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
    }
}
