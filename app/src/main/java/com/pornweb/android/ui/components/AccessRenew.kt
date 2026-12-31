package com.pornweb.android.ui.components

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.pornweb.android.PornWebApp
import com.pornweb.android.data.User
import com.pornweb.android.ui.i18n.LocalAppStrings
import com.pornweb.android.ui.theme.LiquidGlassButton
import com.pornweb.android.ui.theme.LiquidGlassCard
import com.pornweb.android.ui.theme.LiquidGlassDialog
import com.pornweb.android.ui.theme.LiquidGlassSecondaryButton
import com.pornweb.android.ui.theme.LiquidGlassTextField
import com.pornweb.android.ui.theme.PwDanger
import com.pornweb.android.ui.theme.PwMuted
import com.pornweb.android.ui.theme.PwOnBg
import com.pornweb.android.ui.theme.PwWarning
import kotlinx.coroutines.launch

@Composable
fun AccessStatusBanner(
    user: User?,
    onRenew: () -> Unit,
    onUsdtRenew: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (user == null || user.isAdmin == true) return
    val expired = user.needsAccessRenew()
    val soon = user.accessExpiringSoon()
    if (!expired && !soon) return

    val s = LocalAppStrings.current
    val glow = if (expired) PwDanger else PwWarning
    val title = if (expired) {
        s.accessExpiredBannerTitle
    } else {
        val days = user.accessDaysLeft ?: 0
        s.accessSoonBannerTitle(days)
    }
    val subtitle = if (expired) {
        s.accessExpiredBannerSub
    } else {
        s.accessSoonBannerSub
    }

    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        accentGlow = glow,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = glow,
                modifier = Modifier.size(22.dp)
            )
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    color = PwOnBg,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    color = Color.White.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LiquidGlassButton(
                onClick = onRenew,
                height = 38.dp,
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    s.renewByCodeBtn,
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.labelLarge
                )
            }
            if (onUsdtRenew != null) {
                LiquidGlassSecondaryButton(
                    onClick = onUsdtRenew,
                    height = 38.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        s.onlineRenewBtn,
                        color = PwOnBg,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun AccessRenewForm(
    onActivated: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val app = LocalContext.current.applicationContext as PornWebApp
    val c = app.container
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun submit() {
        val normalized = c.normalizeInviteCode(code)
        if (normalized.isBlank()) {
            error = "请输入授权码"
            return
        }
        scope.launch {
            busy = true
            error = null
            try {
                val resp = c.activateAccess(normalized)
                val msg = resp.message?.takeIf { it.isNotBlank() } ?: "续期成功"
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                code = ""
                onActivated()
            } catch (e: Exception) {
                error = c.parseError(e)
            } finally {
                busy = false
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text("授权码续期", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            "输入管理员发放的授权码以续期访问权限（未到期也可续）",
            color = PwMuted,
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(10.dp))
        LiquidGlassTextField(
            value = code,
            onValueChange = { code = it },
            label = "授权码",
            enabled = !busy,
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { visible = !visible }) {
                    Icon(
                        imageVector = if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (visible) "隐藏授权码" else "显示授权码",
                        tint = PwMuted
                    )
                }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
        )
        Text(
            "无连字符大小写均可",
            color = PwMuted,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 5.dp, start = 4.dp)
        )
        if (error != null) {
            Text(
                error!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        LiquidGlassButton(
            onClick = { submit() },
            enabled = !busy,
            height = 44.dp,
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
                    "提交续期",
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
fun AccessRenewDialog(
    onDismiss: () -> Unit,
    onActivated: () -> Unit = {},
    onUsdtRenew: (() -> Unit)? = null
) {
    val app = LocalContext.current.applicationContext as PornWebApp
    val c = app.container
    val context = LocalContext.current
    val s = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun submit() {
        val normalized = c.normalizeInviteCode(code)
        if (normalized.isBlank()) {
            error = s.enterInviteCode
            return
        }
        scope.launch {
            busy = true
            error = null
            try {
                val resp = c.activateAccess(normalized)
                val msg = resp.message?.takeIf { it.isNotBlank() } ?: s.renewSuccessToast
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                onActivated()
                onDismiss()
            } catch (e: Exception) {
                error = c.parseError(e)
            } finally {
                busy = false
            }
        }
    }

    LiquidGlassDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = s.renewDialogTitle,
        content = {
            Text(
                s.renewDialogHint,
                color = PwMuted,
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(12.dp))
            LiquidGlassTextField(
                value = code,
                onValueChange = { code = it },
                label = s.inviteCodeLabel,
                enabled = !busy,
                visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { visible = !visible }) {
                        Icon(
                            imageVector = if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = null,
                            tint = PwMuted
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
            )
            Text(
                s.inviteCodeFormatHint,
                color = PwMuted,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 5.dp, start = 4.dp)
            )
            if (error != null) {
                Text(
                    error!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        },
        actions = {
            if (onUsdtRenew != null) {
                TextButton(
                    onClick = {
                        onDismiss()
                        onUsdtRenew()
                    },
                    enabled = !busy
                ) { Text(s.onlineRenewBtn, color = PwMuted) }
            }
            TextButton(onClick = onDismiss, enabled = !busy) {
                Text(s.cancel, color = PwMuted)
            }
            LiquidGlassButton(
                onClick = { submit() },
                enabled = !busy,
                height = 40.dp,
                contentPadding = PaddingValues(horizontal = 20.dp)
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(
                        s.renewSubmitBtn,
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    )
}

/** Inline renew CTA when a screen got an access-expired error. */
@Composable
fun AccessExpiredErrorPanel(
    message: String,
    onRenew: () -> Unit,
    onUsdtRenew: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        accentGlow = PwDanger,
        contentPadding = PaddingValues(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = PwDanger,
                modifier = Modifier.size(30.dp)
            )
            Text(
                message,
                color = PwOnBg,
                style = MaterialTheme.typography.bodyMedium
            )
            LiquidGlassButton(
                onClick = onRenew,
                height = 44.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    s.renewByCodeBtn,
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.labelLarge
                )
            }
            if (onUsdtRenew != null) {
                LiquidGlassSecondaryButton(
                    onClick = onUsdtRenew,
                    height = 44.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        s.onlineRenewBtn,
                        color = PwOnBg,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}
