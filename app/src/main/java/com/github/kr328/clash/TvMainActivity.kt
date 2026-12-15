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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceBorder
import androidx.tv.material3.ClickableSurfaceColors
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ClickableSurfaceScale
import androidx.tv.material3.ClickableSurfaceShape
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme.colorScheme
import androidx.tv.material3.Surface
import com.github.kr328.clash.common.constants.Intents
import com.github.kr328.clash.design.R
import androidx.lifecycle.lifecycleScope
import com.blankj.utilcode.util.DeviceUtils
import com.blankj.utilcode.util.ScreenUtils
import com.github.kr328.clash.common.util.setUUID
import com.github.kr328.clash.service.model.Profile
import com.github.kr328.clash.util.withProfile
import com.github.kr328.clash.util.startClashService
import kotlinx.coroutines.launch
import com.github.kr328.clash.util.stopClashService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * 电视 / 平板首页：玻璃质感卡片，遥控器方向键操作。
 */
class TvMainActivity : ComponentActivity() {

    private var showAbout by mutableStateOf(false)
    private var showProfiles by mutableStateOf(false)
    private var showProxy by mutableStateOf(false)
    private var showNew by mutableStateOf(false)

    private val qrLauncher = registerForActivityResult(
        io.github.g00fy2.quickie.ScanQRCode()
    ) { result ->
        if (result is io.github.g00fy2.quickie.QRResult.QRSuccess) {
            val url = result.content.rawValue
            if (url.isNullOrBlank()) toast(getString(com.github.kr328.clash.design.R.string.tv_qr_empty)) else createProfile(Profile.Type.Url, url)
        }
    }

    private var pendingProfile: java.util.UUID? = null

    private val propertiesLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uuid = pendingProfile
        pendingProfile = null
        lifecycleScope.launch {
            if (result.resultCode != android.app.Activity.RESULT_OK && uuid != null) {
                runCatching { withProfile { delete(uuid) } }
            }
            showNew = false
            showProfiles = true
        }
    }

    private val vpnPermission =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (it.resultCode == RESULT_OK) maybeStart()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(
            androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_YES
        )
        android.util.Log.i("OkClashTV", "onCreate intent=${intent?.action} showNew=$showNew showProfiles=$showProfiles")
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                if (showAbout) {
                    AboutDialog(onDismiss = { showAbout = false })
                }
                if (showNew) {
                    android.util.Log.i("OkClashTV", "render NewProfile")
                    androidx.activity.compose.BackHandler { showNew = false }
                    TvNewProfileScreen(
                        onBack = { showNew = false },
                        onClipboard = {
                            val text = readClipboard()
                            if (text.isNullOrBlank() || !text.trim().startsWith("https://", true)) {
                                toast(getString(com.github.kr328.clash.design.R.string.tv_clipboard_empty))
                            } else {
                                createProfile(Profile.Type.Url, text.trim())
                            }
                        },
                        onUrl = { createProfile(Profile.Type.Url, "") },
                        onFile = { createProfile(Profile.Type.File, "") },
                        onQr = { qrLauncher.launch(null) }
                    )
                    return@MaterialTheme
                }
                if (showProfiles) {
                    android.util.Log.i("OkClashTV", "render Profiles")
                    androidx.activity.compose.BackHandler { showProfiles = false }
                    TvProfilesScreen(
                        onBack = { showProfiles = false },
                        onNew = { showNew = true }
                    )
                    return@MaterialTheme
                }
                if (showProxy) {
                    android.util.Log.i("OkClashTV", "render Proxy")
                    TvProxyScreen(onBack = { showProxy = false })
                    return@MaterialTheme
                }
                TvHome(
                    onToggle = { maybeStart() },
                    onStop = { stopClashService() },
                    onProfiles = { showProfiles = true },
                    onProxy = { showProxy = true },
                    onSettings = { startActivity(Intent(this, SettingsActivity::class.java)) },
                    onLogs = { startActivity(Intent(this, LogsActivity::class.java)) },
                    onHelp = { startActivity(Intent(this, HelpActivity::class.java)) },
                    onAbout = { showAbout = true }
                )
            }
        }
    }

    private fun readClipboard(): String? {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
            ?: return null
        return cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString()
    }

    private fun toast(msg: String) {
        android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_LONG).show()
    }

    private fun createProfile(type: Profile.Type, source: String) {
        val name = getString(com.github.kr328.clash.design.R.string.new_profile)
        lifecycleScope.launch {
            val uuid = withProfile { create(type, name, source) }
            pendingProfile = uuid
            propertiesLauncher.launch(
                Intent(this@TvMainActivity, PropertiesActivity::class.java)
                    .setUUID(uuid)
            )
        }
    }

    private fun maybeStart() {
        val request = startClashService()
        if (request != null) vpnPermission.launch(request)
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
fun glassBorder(shape: androidx.compose.ui.graphics.Shape, focused: Boolean): Border {
    val top = Color.White.copy(alpha = if (focused) 0.75f else 0.40f)
    val bottom = Color.White.copy(alpha = if (focused) 0.18f else 0.06f)
    return Border(
        BorderStroke(
            width = if (focused) 1.2.dp else 0.8.dp,
            brush = Brush.verticalGradient(listOf(top, bottom))
        ),
        shape=shape
    )
}
val purple = Color(0xFFF56040)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun ControlBtn(modifier:Modifier = Modifier.padding(end = 20.dp), fontSize:Int=18, icon: Any?=null, text: String? = null, tint:Color= Color.White, doit: () -> Unit) {
    val shape: Shape =CircleShape
    val interactionSource = remember { MutableInteractionSource() }
    val isF = interactionSource.collectIsFocusedAsState()
    BorderedFocusableItem(
        color = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            focusedContainerColor = Color.Transparent,
            contentColor = Color.Transparent,
            focusedContentColor = Color.Transparent
        ),
        interactionSource = interactionSource,
        shape = ClickableSurfaceDefaults.shape(shape = shape, focusedShape = shape),
        border = ClickableSurfaceDefaults.border(
            border = glassBorder(shape, false),
            focusedBorder = glassBorder(shape, true)
        ),
        onClick = {
            doit.invoke()
        },
        modifier = modifier
    )
    {
        Box(
            modifier = Modifier
                .then(if (null == text) Modifier.size(if(!DeviceUtils.isTablet())40.dp else 50.dp) else Modifier.height(if(!DeviceUtils.isTablet())40.dp else 50.dp))
                .clip(shape)
                // 玻璃本体：上亮下暗的白色渐变
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (isF.value) 0.26f else 0.16f),
                            Color.White.copy(alpha = if (isF.value) 0.10f else 0.05f)
                        )
                    )
                )
                // 选中时叠一层主题色（半透明）
                .then(
                    if (isF.value) Modifier.background(
                        Brush.horizontalGradient(
                            listOf(purple.copy(alpha = 0.55f), purple.copy(alpha = 0.15f))
                        )
                    ) else Modifier
                )
        )
        {
            // 顶部高光（玻璃反光）
            Box(
                modifier = Modifier
                    .then(if (null == text) Modifier.size(if(!DeviceUtils.isTablet())40.dp else 50.dp) else Modifier.height(if(!DeviceUtils.isTablet())40.dp else 50.dp))
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.White.copy(alpha = 0.22f),
                            0.45f to Color.Transparent
                        )
                    )
            ){
                if (null == text) {
                    // 为图标容器添加左右渐变间隔
                    Box(Modifier.size(if(!DeviceUtils.isTablet())40.dp else 50.dp)) {
                        if (icon is ImageVector)
                            Icon(
                                icon,
                                contentDescription = null,
                                tint = if (isF.value) Color.White else tint,
                                modifier = Modifier
                                    .size(30.dp)
                                    .align(Alignment.Center)
                            )
                        if (icon is Int)
                            Icon(
                                painter = painterResource(icon),
                                contentDescription = null,
                                tint = if (isF.value) Color.White else tint,
                                modifier = Modifier
                                    .size(30.dp)
                                    .align(Alignment.Center)
                            )
                    }
                } else
                {
                    Row(Modifier.height(if(!DeviceUtils.isTablet())40.dp else 50.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = text.toString(),
                            modifier = Modifier.padding(horizontal = 5.dp),
                            style = MaterialTheme.typography.bodyMedium .copy(
                                fontSize = fontSize.sp,
                                letterSpacing = 1.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                color = tint
                            ),
                        )

                        Box(Modifier.size(if(!DeviceUtils.isTablet())40.dp else 50.dp)) {
                            if (icon is ImageVector)
                                Icon(
                                    icon,
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .align(Alignment.Center)
                                )
                            if (icon is Int)
                                Icon(
                                    painter = painterResource(icon),
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .align(Alignment.Center)
                                )
                        }
                    }
                }
            }
        }
    }
}
@OptIn(ExperimentalFoundationApi::class, ExperimentalTvMaterial3Api::class)
@Composable
fun BorderedFocusableItem(
    modifier: Modifier = Modifier,
    borderRadius: Dp = 3.dp,
    scallF: Float= 1.05f,
    fbcolor:Color=Color.LightGray,
    scale: ClickableSurfaceScale = ClickableSurfaceDefaults.scale(focusedScale = scallF),
    color: ClickableSurfaceColors = ClickableSurfaceDefaults.colors(
        containerColor = colorScheme.onSurface,
        focusedContainerColor = colorScheme.onSurface,
        contentColor = colorScheme.surface,
        focusedContentColor = colorScheme.onSurface
    ),
    withBord:Boolean=true,
    shape: ClickableSurfaceShape = ClickableSurfaceDefaults.shape(
        shape = RoundedCornerShape(borderRadius),
        focusedShape = RoundedCornerShape(borderRadius)
    ),
    border: ClickableSurfaceBorder = ClickableSurfaceDefaults.border(
        focusedBorder = Border(
            BorderStroke(
                width =if(withBord) 3.dp else 0.dp,
                color =if(withBord) fbcolor else Color.Transparent
            ),
            shape = if(shape==ClickableSurfaceDefaults.shape(
                    shape = CircleShape,
                    focusedShape = CircleShape
                )) CircleShape else RoundedCornerShape(borderRadius)
        )
    ),

    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?=null,
    onDoubleClick: (() -> Unit)?=null,
    content: @Composable (BoxScope.() -> Unit)
) {

    val isHover= interactionSource.collectIsHoveredAsState()
    Surface(
        interactionSource=interactionSource,
        onClick = { onClick()
        },
        scale = scale,
        colors = color,
        border = border,
        shape = shape,
        modifier =
            modifier
//                .then(if(isHover.value)modifier.focusRequester(foc) else modifier)
                .scale(if(isHover.value) 1.1f else 1.0f)
                .combinedClickable(
                    enabled = true,
                    onClickLabel = null,
                    onLongClickLabel = null,
                    onLongClick = onLongClick,
                    onDoubleClick = onDoubleClick,
                    onClick = { onClick.invoke() },
                    role = null,
                    indication = null,
                    interactionSource = interactionSource
                )
                .hoverable(interactionSource = interactionSource)
                .focusable(interactionSource = interactionSource)
    ) {
        content()
    }
}

@Composable
private fun BorderedFocusableItemPrev() {
    BorderedFocusableItem(onClick = {}) {
        androidx.tv.material3.Text(text = "Preview Text")
    }
}

@Composable
private fun TvHome(
    onToggle: () -> Unit,
    onStop: () -> Unit,
    onProfiles: () -> Unit,
    onProxy: () -> Unit,
    onSettings: () -> Unit,
    onLogs: () -> Unit,
    onHelp: () -> Unit,
    onAbout: () -> Unit
) {
    val running = rememberRunningState()
    android.util.Log.i("OkClashTV", "render Home running=$running landscape=${ScreenUtils.isLandscape()}")
    var hasProfile by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        hasProfile = runCatching {
            withContext(Dispatchers.IO) {
                withProfile { queryActive() } != null
            }
        }.getOrDefault(false)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0A0A0F), Color(0xFF14141C), Color(0xFF0A0A0F))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (ScreenUtils.isLandscape()) 64.dp else 20.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.tv_title),
                    color = Color.White,
                    fontSize = if (ScreenUtils.isLandscape()) 44.sp else 35.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1.0f))
                ControlBtn(icon = Icons.Default.Info, doit = onAbout)
                ControlBtn(icon = com.github.kr328.clash.R.drawable.baseline_question_mark_24, doit = onHelp)
            }
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth()){
                tvIconBtnText(text =  "● " + stringResource(
                    if (running) R.string.tv_status_running else R.string.tv_status_stopped
                ), icon = if(running) com.github.kr328.clash.R.drawable.baseline_run_circle_24 else com.github.kr328.clash.R.drawable.baseline_running_with_errors_24, tint = if(running)purple.copy(alpha = 0.7f) else Color.White.copy(0.5f)) { }
            }
            Spacer(Modifier.height(44.dp))
            val context = LocalContext.current
            val nodeAction: () -> Unit = {
                if (!running) {
                    android.widget.Toast.makeText(context, context.getString(com.github.kr328.clash.design.R.string.tv_start_proxy_first), android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    onProxy()
                }
            }
            val actions = buildList {
                if (hasProfile) {
                    add(stringResource(R.string.tv_start) to onToggle)
                    add(stringResource(R.string.tv_stop) to onStop)
                }
                add(stringResource(R.string.tv_profiles) to onProfiles)
                add(stringResource(com.github.kr328.clash.design.R.string.tv_nodes) to nodeAction)
                add(stringResource(R.string.tv_settings) to onSettings)
                add(stringResource(R.string.tv_logs) to onLogs)
            }
            if (ScreenUtils.isLandscape()) {
                actions.chunked(2).forEachIndexed { index, row ->
                    if (index > 0) Spacer(Modifier.height(24.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        row.forEach { (label, action) ->
                            TvButton(
                                label,
                                Modifier.weight(1f),
                                onToggle == action && running||onStop==action&&!running||(action == nodeAction && !running),
                                action
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    items(actions) { (label, action) ->
                        TvButton(
                            label,
                            Modifier.fillMaxWidth(),
                            onToggle == action && running||onStop==action&&!running||(action == nodeAction && !running),
                            action
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TvButton(
    text: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = CircleShape
    BorderedFocusableItem(
        modifier = modifier.height(84.dp),
        interactionSource = interaction,
        color = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            focusedContainerColor = Color.Transparent,
            contentColor = Color.White,
            focusedContentColor = Color(0xFFF7D774)
        ),
        shape = ClickableSurfaceDefaults.shape(shape = shape, focusedShape = shape),
        border = ClickableSurfaceDefaults.border(
            border = glassBorder(shape, false),
            focusedBorder = glassBorder(shape, true)
        ),
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (focused) 0.22f else 0.12f),
                            Color.White.copy(alpha = if (focused) 0.10f else 0.04f)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = if (focused) Color(0xFFF7D774) else if (highlighted) Color.White.copy(alpha = 0.5f) else Color.White,
                fontSize =if(!DeviceUtils.isTablet()) 22.sp else 26.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/** 标题旁圆形 info 按钮 */

@Composable
private fun AboutDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("OK") }
        },
        title = { Text(stringResource(R.string.about_title)) },
        text = {
            Column {
                Text("OkClash Meta")
                Text(stringResource(R.string.about_version) + " " + BuildConfig.VERSION_NAME)
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.about_desc))
            }
        }
    )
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

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun tvIconBtnText(
    modifier: Modifier=Modifier,
    icon: Any,
    text:String,
    tint:Color,
    smallText: Boolean=false,
    autoHiddenText: Boolean=false,
    onClick: () -> Unit,
){
    val interactionSource = remember { MutableInteractionSource() }
    val fcd=interactionSource.collectIsFocusedAsState()
    val focusRequester=remember { FocusRequester() }
    BorderedFocusableItem(  interactionSource=interactionSource,color = ClickableSurfaceDefaults.colors(
        containerColor = Color.Transparent,
        focusedContainerColor = Color.White,
        contentColor =  Color.Transparent,
        focusedContentColor = Color.Transparent
    ), withBord = false,onClick = {
        if(!autoHiddenText||fcd.value){
            onClick.invoke()
        }else{
            runCatching { focusRequester.requestFocus() }
            AppScope.launch {
                delay(300)
                onClick.invoke()
            }
        }
    }, modifier = modifier.then(if (null == text) Modifier.size(if(!DeviceUtils.isTablet())40.dp else 50.dp) else Modifier.height(if(!DeviceUtils.isTablet())40.dp else 50.dp)).focusRequester(focusRequester)
        ,  shape = ClickableSurfaceDefaults.shape(
            shape = CircleShape,
            focusedShape = CircleShape
        )
    ){
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxHeight()){
            if(!autoHiddenText||fcd.value)
                Text(
                    text = text,
                    modifier = Modifier.basicMarquee(10)
                        .padding(
                            horizontal = 5.dp,
                        ),
                    maxLines = 1,
                    style = MaterialTheme.typography.bodyLarge .copy(
                        fontSize =((if(!DeviceUtils.isTablet()) 22 else 26)-if(smallText)10 else 0).sp,
                        letterSpacing = 3.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        color =if(fcd.value) Color.Black else tint
                    ),
                )
            if(icon is Int){
                Icon(
                    modifier = Modifier.padding(horizontal = 15.dp)
                        .size(if(!DeviceUtils.isTablet()) 22.dp else 26.dp),
                    painter = painterResource(id =icon),
                    contentDescription = "close",
                    tint =  if(fcd.value) Color.Black else tint
                )
            }
            if(icon is ImageVector){
                Icon(
                    modifier = Modifier.padding(horizontal = 15.dp)
                        .size(if(!DeviceUtils.isTablet()) 22.dp else 26.dp),
                    imageVector = icon,
                    contentDescription = "close",
                    tint =  if(fcd.value) Color.Black else tint
                )
            }
        }

    }
}
object AppScope : CoroutineScope {
    override val coroutineContext = Dispatchers.Main.immediate + SupervisorJob()
}