package com.github.kr328.clash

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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import com.blankj.utilcode.util.DeviceUtils
import com.blankj.utilcode.util.ScreenUtils
import com.github.kr328.clash.design.R

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvNewProfileScreen(
    onBack: () -> Unit,
    onClipboard: () -> Unit,
    onUrl: () -> Unit,
    onFile: () -> Unit,
    onQr: () -> Unit
) {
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
                .padding(horizontal =if(!DeviceUtils.isTablet())20.dp else  64.dp, vertical = 40.dp),
            verticalArrangement =if(ScreenUtils.isLandscape()) Arrangement.Center else Arrangement.Top
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.np_title),
                    color = Color.White,
                    fontSize =if(!DeviceUtils.isTablet())28.sp else  34.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(24.dp))
                ControlBtn(icon = Icons.Default.Info) { onQr() }
            }
            Spacer(Modifier.height(32.dp))
            val options = listOf(
                Triple(stringResource(R.string.np_clipboard), stringResource(R.string.np_clipboard_desc), onClipboard),
                Triple(stringResource(R.string.np_url), stringResource(R.string.np_url_desc), onUrl),
                Triple(stringResource(R.string.np_file), stringResource(R.string.np_file_desc), onFile),
                Triple(stringResource(R.string.np_qr), stringResource(R.string.np_qr_desc), onQr)
            )
            if (ScreenUtils.isLandscape()) {
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    OptionCard(options[0].first, options[0].second, Modifier.weight(1f), options[0].third)
                    OptionCard(options[1].first, options[1].second, Modifier.weight(1f), options[1].third)
                }
                Spacer(Modifier.height(24.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    OptionCard(options[2].first, options[2].second, Modifier.weight(1f), options[2].third)
                    OptionCard(options[3].first, options[3].second, Modifier.weight(1f), options[3].third)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    items(options) { (title, desc, action) ->
                        OptionCard(title, desc, Modifier.fillMaxWidth(), action)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun OptionCard(title: String, desc: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    BorderedFocusableItem(modifier = modifier.height(120.dp), onClick = onClick) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = title, color = Color.White, fontSize =if(!DeviceUtils.isTablet())22.sp else 26.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text(text = desc, color = Color(0xFF9E9EA8), fontSize = if(!DeviceUtils.isTablet())14.sp else 18.sp)
        }
    }
}
