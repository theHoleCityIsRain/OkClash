package com.github.kr328.clash

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import com.blankj.utilcode.util.DeviceUtils
import com.github.kr328.clash.common.util.setUUID
import com.github.kr328.clash.service.model.Profile
import com.github.kr328.clash.util.withProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 大屏「订阅配置」：标题栏带同步 / 新建，每条配置一行，右侧编辑按钮。
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvProfilesScreen(onBack: () -> Unit, onNew: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var profiles = remember { mutableStateListOf<Profile>() }
    var syncing by remember { mutableStateOf(false) }

    suspend fun reload() {
        profiles.clear()
        profiles.addAll( withContext(Dispatchers.IO) { withProfile { queryAll() } })
    }

    val editLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { scope.launch { reload() } }

    LaunchedEffect(Unit) { reload() }

    BackHandler { onBack() }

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
                .padding(horizontal = if(!DeviceUtils.isTablet())20.dp else  64.dp, vertical = 40.dp)
        ) {
            // 标题 + 同步 + 新建
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(com.github.kr328.clash.design.R.string.tv_profiles),
                    color = Color.White,
                    fontSize =if(!DeviceUtils.isTablet())28.sp else  34.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1.0f))
                ControlBtn(icon = Icons.Default.Refresh) {
                    if (!syncing) {
                        syncing = true
                        scope.launch {
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    withProfile { profiles.forEach { update(it.uuid) } }
                                }
                            }
                            reload()
                            syncing = false
                        }
                    }
                }
                ControlBtn(icon = Icons.Default.Add) { onNew() }
            }
            Spacer(Modifier.height(28.dp))
            if (profiles.isEmpty()) {
                Text(
                    text = stringResource(com.github.kr328.clash.design.R.string.tv_no_profiles),
                    color = Color(0xFF8E8E98),
                    fontSize =if(!DeviceUtils.isTablet())17.sp else  20.sp
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    items(profiles, key = { it.uuid }) { profile ->
                        val isActive=remember { mutableStateOf(profile.active) }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BorderedFocusableItem(
                                modifier = Modifier.weight(1f),
                                borderRadius=40.dp,
                                onClick = {
                                    scope.launch {
                                        withContext(Dispatchers.IO) {
                                            withProfile { setActive(profile)
                                                isActive.value=true
                                                reload()

                                            }
                                        }

                                    }
                                }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(108.dp)
                                        .padding(horizontal = 24.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = profile.name,
                                            color = Color.White,
                                            fontSize = if(DeviceUtils.isTablet()) 24.sp else 20.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = profile.source.ifBlank { stringResource(com.github.kr328.clash.design.R.string.tv_no_address) },
                                            color = Color(0xFFB8B8C2),
                                            fontSize = if(DeviceUtils.isTablet()) 15.sp else 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = stringResource(profileTypeRes(profile.type)) + " · " +
                                                    stringResource(com.github.kr328.clash.design.R.string.tv_updated_prefix) + formatProfileTime(profile.updatedAt, stringResource(com.github.kr328.clash.design.R.string.tv_not_updated)) +
                                                    trafficLabel(profile),
                                            color = Color(0xFF7E7E8A),
                                            fontSize = if(DeviceUtils.isTablet()) 13.sp else 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = if (isActive.value) stringResource(com.github.kr328.clash.design.R.string.tv_in_use) else "",
                                        color = Color(0xFF4CD964),
                                        fontSize =if(DeviceUtils.isTablet()) 16.sp else 13.sp,
                                    )
                                }
                            }
                            Spacer(Modifier.width(16.dp))
                            ControlBtn(icon = Icons.Default.Edit) {
                                editLauncher.launch(
                                    Intent(context, PropertiesActivity::class.java)
                                        .setUUID(profile.uuid)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun profileTypeRes(type: Profile.Type): Int = when (type) {
    Profile.Type.Url -> com.github.kr328.clash.design.R.string.tv_type_url
    Profile.Type.File -> com.github.kr328.clash.design.R.string.tv_type_file
    Profile.Type.External -> com.github.kr328.clash.design.R.string.tv_type_external
}

private fun formatProfileTime(ts: Long, notUpdated: String): String =
    if (ts <= 0L) notUpdated else SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(ts))

private fun trafficLabel(profile: Profile): String {
    if (profile.total <= 0L) return ""
    fun mb(v: Long) = String.format(Locale.getDefault(), "%.1f", v / 1048576.0)
    return " · ${mb(profile.upload + profile.download)}/${mb(profile.total)} MB"
}
