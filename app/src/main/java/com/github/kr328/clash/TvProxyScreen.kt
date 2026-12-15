package com.github.kr328.clash

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import com.blankj.utilcode.util.DeviceUtils
import com.blankj.utilcode.util.ScreenUtils
import com.github.kr328.clash.core.model.Proxy
import com.github.kr328.clash.core.model.ProxySort
import com.github.kr328.clash.util.withClash
import kotlinx.coroutines.launch

private val NodeContainer = Color(0xFF1F1F1F)
private val NodeBtnColor = Color(0xFF2C2C2C)
private val NodeFocusColor = Color(0xFFFF4500)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun NodeFlatButton(
    modifier: Modifier = Modifier,
    text: String,
    icon: Any? = null,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    BorderedFocusableItem(
        modifier = modifier.height(54.dp),
        interactionSource = interaction,
        color = ClickableSurfaceDefaults.colors(
            containerColor = NodeBtnColor,
            focusedContainerColor = NodeFocusColor,
            contentColor = Color.White,
            focusedContentColor = Color.White
        ),
        shape = ClickableSurfaceDefaults.shape(
            shape = RoundedCornerShape(27.dp),
            focusedShape = RoundedCornerShape(27.dp)
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(0.dp, Color.Transparent), shape = RoundedCornerShape(27.dp)),
            focusedBorder = Border(BorderStroke(0.dp, Color.Transparent), shape = RoundedCornerShape(27.dp))
        ),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon is Int) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(8.dp))
            } else if (icon is ImageVector) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(text = text, color = Color.White, fontSize = 18.sp)
        }
    }
}

private fun delayLabel(delay: Int, timeout: String): String = when {
    delay >= 65535 -> timeout
    delay > 0 -> "${delay} ms"
    delay == 0 -> timeout
    else -> ""
}

private data class TvProxyGroup(
    val name: String,
    val type: String,
    val now: String,
    val proxies: List<Proxy>
)

/**
 * 电视端「节点」选择：列出所有代理组，点进去手动切换节点。
 * 选择直接写回 Clash（patchSelector），无需重启服务。
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvProxyScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var groups by remember { mutableStateOf<List<TvProxyGroup>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var openName by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf("") }
    var testing by remember { mutableStateOf(false) }

    val timeoutText = stringResource(com.github.kr328.clash.design.R.string.tv_timeout)
    val currentFmt = stringResource(com.github.kr328.clash.design.R.string.tv_current_node_fmt)
    val autoGroupNoSwitch = stringResource(com.github.kr328.clash.design.R.string.tv_auto_group_no_switch)
    val switchFailed = stringResource(com.github.kr328.clash.design.R.string.tv_switch_failed)

    fun updateNotice() {
        val g = groups.firstOrNull { it.name == openName } ?: return
        val cur = g.proxies.firstOrNull { it.name == g.now }
        val d = delayLabel(cur?.delay ?: -1, timeoutText)
        notice = String.format(currentFmt, g.now) + if (d.isNotEmpty()) "   / $d" else ""
    }

    suspend fun reload() {
        runCatching {
            groups = withClash {
                queryProxyGroupNames(true).mapNotNull { n ->
                    runCatching {
                        val g = queryProxyGroup(n, ProxySort.Default)
                        TvProxyGroup(n, g.type, g.now, g.proxies)
                    }.getOrNull()
                }
            }
        }
        android.util.Log.i("OkClashTV", "proxy groups: " + groups.joinToString { "${it.name}=${it.now}(${it.type})" })
        // 只有一个分组时，直接进入节点列表
        if (openName == null && groups.size == 1) openName = groups[0].name
        updateNotice()
        loading = false
    }

    LaunchedEffect(Unit) { reload() }
    LaunchedEffect(openName) { updateNotice() }

    BackHandler {
        if (openName != null) openName = null else onBack()
    }

    val openGroup = groups.firstOrNull { it.name == openName }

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
                .padding(horizontal = if (DeviceUtils.isTablet()) 64.dp else 20.dp, vertical = 40.dp)
        ) {
            Column(Modifier.padding(start = 20.dp)){
                if(!ScreenUtils.isLandscape())
                    Text(
                        text = if (openGroup != null) openGroup.name else stringResource(com.github.kr328.clash.design.R.string.tv_nodes),
                        color = Color.White,
                        fontSize = if (DeviceUtils.isTablet()) 30.sp else 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                if (notice.isNotEmpty()&& !ScreenUtils.isLandscape()) {
                    tvIconBtnText(text = notice, smallText = true, icon = com.github.kr328.clash.R.drawable.baseline_run_circle_24, tint = Color.White) { }
                    Spacer(Modifier.height(10.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if(ScreenUtils.isLandscape())
                    Text(
                        text = if (openGroup != null) openGroup.name else stringResource(com.github.kr328.clash.design.R.string.tv_nodes),
                        color = Color.White,
                        fontSize = if (DeviceUtils.isTablet()) 34.sp else 25.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.weight(1f))
                    if(!ScreenUtils.isLandscape()){
                        ControlBtn(text = if (testing) stringResource(com.github.kr328.clash.design.R.string.tv_speed_testing) else stringResource(com.github.kr328.clash.design.R.string.tv_speed_test), icon = R.drawable.baseline_connecting_airports_24) {
                            if (!testing) {
                                testing = true
                                scope.launch {
                                    runCatching {
                                        withClash {
                                            groups.forEach { g ->
                                                runCatching { healthCheck(g.name) }
                                            }
                                        }
                                    }
                                    reload()
                                    testing = false
                                }
                            }
                        }
                        ControlBtn( icon = Icons.Default.Refresh) {
                            scope.launch { loading = true; reload() }
                        }
                    }

                }
                Spacer(Modifier.height(8.dp))
                if (notice.isNotEmpty()&& ScreenUtils.isLandscape()) {
                    tvIconBtnText(text = notice, smallText = true, icon = com.github.kr328.clash.R.drawable.baseline_run_circle_24, tint = Color.White) { }
                    Spacer(Modifier.height(10.dp))
                }
            }

            Row(){
                if(ScreenUtils.isLandscape()){
                    Box(Modifier.clip(RoundedCornerShape(40.dp))){
                        Column(
                            Modifier.width(150.dp).fillMaxHeight().background(NodeContainer),
                            horizontalAlignment = Alignment.CenterHorizontally
                        )
                        {
                            NodeFlatButton(modifier = Modifier.padding(10.dp), text = if (testing) stringResource(com.github.kr328.clash.design.R.string.tv_speed_testing) else stringResource(com.github.kr328.clash.design.R.string.tv_speed_test), icon = R.drawable.baseline_connecting_airports_24) {
                                if (!testing) {
                                    testing = true
                                    scope.launch {
                                        runCatching {
                                            withClash {
                                                groups.forEach { g ->
                                                    runCatching { healthCheck(g.name) }
                                                }
                                            }
                                        }
                                        reload()
                                        testing = false
                                    }
                                }
                            }
                            Spacer(Modifier.height(30.dp))
                            NodeFlatButton(modifier = Modifier.padding(10.dp), text = stringResource(com.github.kr328.clash.design.R.string.tv_refresh), icon = Icons.Default.Refresh) {
                                scope.launch { loading = true; reload() }
                            } }
                        Spacer(Modifier.width(10.dp))
                    }
                }
                if (loading) {
                    tvIconBtnText(text = stringResource(com.github.kr328.clash.design.R.string.tv_loading), icon = com.github.kr328.clash.R.drawable.baseline_wifi_protected_setup_24, tint =purple.copy(alpha = 0.5f)) { }
                } else if (openGroup != null)
                {
                    // 节点列表
                    if (openGroup.type != "Selector") {
                        Text(
                            text = stringResource(com.github.kr328.clash.design.R.string.tv_auto_group_fmt, openGroup.type, openGroup.now),
                            color = Color(0xFF9E9EA8),
                            fontSize = if (DeviceUtils.isTablet()) 18.sp else 15.sp
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(openGroup.proxies, key = { it.name }) { proxy ->
                            val selected = proxy.name == openGroup.now
                            val selectable = openGroup.type == "Selector"
                            BorderedFocusableItem(
                                modifier = Modifier.fillMaxWidth().height(90.dp),
                                borderRadius = 36.dp,
                                color = ClickableSurfaceDefaults.colors(
                                    containerColor = NodeContainer,
                                    focusedContainerColor = NodeFocusColor,
                                    contentColor = Color.White,
                                    focusedContentColor = Color.White
                                ),
                                onClick = {
                                    if (!selectable) {
                                        notice = autoGroupNoSwitch
                                    } else {
                                        scope.launch {
                                            val ok = runCatching {
                                                withClash { patchSelector(openGroup.name, proxy.name) }
                                            }.getOrDefault(false)
                                            android.util.Log.i("OkClashTV", "select group=${openGroup.name} node=${proxy.name} ok=$ok")
                                            if (ok) {
                                                groups = groups.map { g ->
                                                    if (g.name == openGroup.name) g.copy(now = proxy.name) else g
                                                }
                                                updateNotice()
                                            } else {
                                                notice = switchFailed
                                            }
                                        }
                                    }
                                },
                                scallF = 1.0f
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth().align(Alignment.Center)
                                        .padding(horizontal = 24.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                )
                                {
                                    Text(
                                        modifier = Modifier.weight(1f),
                                        text = proxy.name,
                                        color = if (selected) purple else Color.White,
                                        fontSize = if (DeviceUtils.isTablet()) 22.sp else 18.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                    val delayText = when {
                                        proxy.delay >= 65535 -> timeoutText
                                        proxy.delay > 0 -> "${proxy.delay} ms"
                                        proxy.delay == 0 -> timeoutText
                                        else -> ""
                                    }
                                    if (delayText.isNotEmpty()) {
                                        Text(
                                            text = delayText,
                                            color = when {
                                                proxy.delay > 0 -> Color(0xFF4CD964)
                                                else -> Color(0xFFFF5555)
                                            },
                                            fontSize = if (DeviceUtils.isTablet()) 18.sp else 15.sp
                                        )
                                        Spacer(Modifier.width(16.dp))
                                    }
                                    if (selected) Text(
                                        text = stringResource(com.github.kr328.clash.design.R.string.tv_current_label),
                                        color = Color(0xFF4CD964),
                                        fontSize = if (DeviceUtils.isTablet()) 18.sp else 15.sp
                                    )
                                }
                            }
                        }
                    }
                } else
                {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        items(groups, key = { it.name }) { group ->
                            BorderedFocusableItem(
                                modifier = Modifier.fillMaxWidth().height(100.dp),
                                borderRadius = 42.dp,
                                scallF = 1.0f,
                                onClick = {
                                    notice = ""
                                    openName = group.name
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                )
                                {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = group.name,
                                            color = Color.White,
                                            fontSize = if (DeviceUtils.isTablet()) 23.sp else 19.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = stringResource(com.github.kr328.clash.design.R.string.tv_group_current_fmt, group.now) + if (group.type != "Selector") stringResource(com.github.kr328.clash.design.R.string.tv_auto_suffix) else "",
                                            color = Color(0xFF9E9EA8),
                                            fontSize = if (DeviceUtils.isTablet()) 16.sp else 13.sp
                                        )
                                    }
                                    Text(
                                        text = if (group.type == "Selector") stringResource(com.github.kr328.clash.design.R.string.tv_switchable) else group.type,
                                        color = if (group.type == "Selector") Color(0xFF4CD964) else Color(0xFF9E9EA8),
                                        fontSize = if (DeviceUtils.isTablet()) 16.sp else 13.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }


    }
}
