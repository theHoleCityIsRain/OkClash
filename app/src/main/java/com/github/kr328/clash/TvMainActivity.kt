package com.github.kr328.clash

import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.github.kr328.clash.design.R
import androidx.core.content.ContextCompat
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.kr328.clash.common.constants.Intents
import com.github.kr328.clash.util.startClashService
import com.github.kr328.clash.util.stopClashService

/**
 * TV 首页：大卡片 + 遥控器方向键操作。
 */
class TvMainActivity : ComponentActivity() {

    private val vpnPermission =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (it.resultCode == RESULT_OK) maybeStart()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(
            androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES
        )
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                TvHome(
                    onToggle = { maybeStart() },
                    onStop = { stopClashService() },
                    onProfiles = { startActivity(Intent(this, ProfilesActivity::class.java)) },
                    onSettings = { startActivity(Intent(this, AppSettingsActivity::class.java)) }
                )
            }
        }
    }

    private fun maybeStart() {
        val request = startClashService()
        if (request != null) vpnPermission.launch(request)
    }
}

@Composable
private fun TvHome(
    onToggle: () -> Unit,
    onStop: () -> Unit,
    onProfiles: () -> Unit,
    onSettings: () -> Unit
) {
    val first = remember { FocusRequester() }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF101014))
            .padding(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.tv_title),
            color = Color.White,
            fontSize = 40.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        val running = rememberRunningState()
        Text(
            text = if (running) "● " + stringResource(R.string.tv_status_running) else "● " + stringResource(R.string.tv_status_stopped),
            color = if (running) Color(0xFF4CAF50) else Color(0xFF9E9EA8),
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.tv_hint),
            color = Color(0xFF9E9EA8),
            fontSize = 18.sp
        )
        Spacer(Modifier.height(40.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            TvButton(stringResource(R.string.tv_start), Modifier.focusRequester(first), onToggle)
            TvButton(stringResource(R.string.tv_stop), Modifier, onStop)
        }
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            TvButton(stringResource(R.string.tv_profiles), Modifier, onProfiles)
            TvButton(stringResource(R.string.tv_settings), Modifier, onSettings)
        }
    }
}

@Composable
private fun rememberRunningState(): Boolean {
    val context = LocalContext.current
    var running by remember { mutableStateOf(isServiceRunning(context)) }
    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intents.ACTION_CLASH_STARTED -> running = true
                    Intents.ACTION_CLASH_STOPPED -> running = false
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intents.ACTION_CLASH_STARTED)
            addAction(Intents.ACTION_CLASH_STOPPED)
        }
        ContextCompat.registerReceiver(
            context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    return running
}

private fun isServiceRunning(context: Context): Boolean {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
    return am.getRunningServices(Int.MAX_VALUE).any {
        it.service.packageName == context.packageName &&
            (it.service.className.endsWith("ClashService") || it.service.className.endsWith("TunService"))
    }
}

@Composable
private fun TvButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val focused = source.collectIsFocusedAsState().value
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .width(320.dp)
            .height(84.dp)
            .border(
                width = if (focused) 3.dp else 1.dp,
                color = if (focused) Color(0xFFF5C542) else Color(0xFF2E2E38),
                shape = shape
            )
            .background(if (focused) Color(0xFF23232C) else Color(0xFF191920), shape)
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .focusable(interactionSource = source),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (focused) Color(0xFFF5C542) else Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
