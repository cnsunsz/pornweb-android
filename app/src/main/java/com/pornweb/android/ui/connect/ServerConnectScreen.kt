package com.pornweb.android.ui.connect

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pornweb.android.PornWebApp
import com.pornweb.android.data.ServerStore
import com.pornweb.android.ui.components.BrandLogo
import com.pornweb.android.ui.i18n.LocalAppStrings
import com.pornweb.android.ui.theme.LiquidGlassBadge
import com.pornweb.android.ui.theme.LiquidGlassButton
import com.pornweb.android.ui.theme.PwAccent
import com.pornweb.android.ui.theme.PwAccentGlow
import com.pornweb.android.ui.theme.PwMuted
import com.pornweb.android.ui.theme.liquidGlass
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch

@Composable
fun ServerConnectScreen(onConnected: () -> Unit) {
    val app = LocalContext.current.applicationContext as PornWebApp
    val container = app.container
    val s = LocalAppStrings.current
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val bgHaze = remember { HazeState() }

    fun run(connectAfter: Boolean) {
        scope.launch {
            busy = true
            message = null
            try {
                container.serverStore.baseUrl = ServerStore.DEFAULT_URL
                val health = container.api.health()
                val ok = health.status.equals("ok", true) || !health.app.isNullOrBlank()
                if (ok) {
                    message = "已连接到 ${health.app ?: "服务器"}"
                    if (connectAfter) {
                        container.serverStore.connected = true
                        onConnected()
                    }
                } else {
                    message = "服务器响应异常"
                }
            } catch (e: Exception) {
                message = container.parseError(e)
            } finally {
                busy = false
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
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
                        PwAccent.copy(alpha = 0.28f),
                        PwAccent.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.78f, h * 0.30f),
                    radius = w * 0.68f
                ),
                radius = w * 0.68f,
                center = Offset(w * 0.78f, h * 0.30f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF3B82F6).copy(alpha = 0.24f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.22f, h * 0.70f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.22f, h * 0.70f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(
                        shape = RoundedCornerShape(28.dp),
                        hazeState = bgHaze,
                        blurRadius = 32.dp,
                        tint = Color(0xFF131826),
                        tintAlpha = 0.56f,
                        borderWidth = 1.dp,
                        elevation = 24.dp
                    )
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BrandLogo(size = 38.dp, breathe = true)
                Text(
                    s.connectServerSubtitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = PwMuted,
                    modifier = Modifier.padding(top = 14.dp)
                )
                Spacer(Modifier.height(14.dp))
                LiquidGlassBadge(
                    text = "web.cnsz.kdns.fr",
                    accent = PwAccentGlow,
                    leadingIcon = Icons.Rounded.Dns
                )
                Spacer(Modifier.height(26.dp))
                LiquidGlassButton(
                    onClick = { run(true) },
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
                            s.connectServerBtn,
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                if (message != null) {
                    Text(
                        message!!,
                        color = PwMuted,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 14.dp)
                    )
                }
            }
        }
    }
}
