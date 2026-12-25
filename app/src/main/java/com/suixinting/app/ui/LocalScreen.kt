package com.suixinting.app.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.suixinting.app.data.LocalLibrary
import com.suixinting.app.player.PlayerViewModel

@Composable
fun LocalScreen(vm: PlayerViewModel, onMenu: () -> Unit) {
    val ctx = LocalContext.current
    val tracks by vm.local.collectAsState()
    val scanning by vm.scanning.collectAsState()
    val pState by vm.state.collectAsState()

    var perm by remember { mutableStateOf(LocalLibrary.hasAudioPermission(ctx)) }
    var manager by remember { mutableStateOf(LocalLibrary.isAllFilesManager(ctx)) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        perm = ok
        vm.refreshLocal()
    }
    val managerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        manager = LocalLibrary.isAllFilesManager(ctx)
        vm.refreshLocal()
    }

    LaunchedEffect(Unit) { vm.refreshLocal() }

    Column(Modifier.fillMaxSize()) {
        ScreenTopBar("本地音乐", onMenu, trailing = {
            IconButton(onClick = { vm.refreshLocal() }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "刷新")
            }
        })

        if (!perm) {
            InfoCard(
                title = "需要「音频」权限",
                body = "这样才能扫描手机里的音乐。文件只在本地读取，不会上传。",
                action = "允许",
                onAction = { permLauncher.launch(LocalLibrary.audioPermission()) }
            )
        } else {
            if (!manager && Build.VERSION.SDK_INT >= 30) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "想扫「文档/音匣」里的歌？需要给它「所有文件访问权限」",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        val pkg = Uri.parse("package:${ctx.packageName}")
                        val ok = runCatching {
                            managerLauncher.launch(
                                Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, pkg)
                            )
                        }.isSuccess
                        if (!ok) {
                            runCatching {
                                managerLauncher.launch(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                            }
                        }
                    }) { Text("去授权", fontWeight = FontWeight.SemiBold) }
                }
            }

            if (scanning) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }

            when {
                scanning && tracks.isEmpty() -> Box(Modifier.fillMaxSize())
                tracks.isEmpty() -> EmptyBox("🎧", "还没有本地音乐", "先用「音匣」把歌转出来，再回来刷新一下～")
                else -> {
                    Text(
                        "共 ${tracks.size} 首",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        itemsIndexed(tracks) { i, t ->
                            TrackRow(t, active = pState.current?.key == t.key) {
                                vm.playFrom(tracks, i)
                            }
                        }
                    }
                }
            }
        }
    }
}