package com.suixinting.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.suixinting.app.player.PlayerViewModel
import kotlinx.coroutines.launch

enum class Dest { LOCAL, ONLINE, SETTINGS }

@Composable
fun AppRoot() {
    val playerVm: PlayerViewModel = viewModel()
    val onlineVm: OnlineViewModel = viewModel()
    val state by playerVm.state.collectAsState()

    val snackbar = remember { SnackbarHostState() }
    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var dest by remember { mutableStateOf(Dest.LOCAL) }
    var showPlayer by remember { mutableStateOf(false) }

    val ctx = LocalContext.current
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(Unit) {
        playerVm.events.collect { snackbar.showSnackbar(it) }
    }

    Box(Modifier.fillMaxSize()) {
        ModalNavigationDrawer(
            drawerState = drawer,
            drawerContent = {
                DrawerPanel(dest) {
                    dest = it
                    scope.launch { drawer.close() }
                }
            }
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                Column(Modifier.fillMaxSize()) {
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        when (dest) {
                            Dest.LOCAL -> LocalScreen(playerVm, onMenu = { scope.launch { drawer.open() } })
                            Dest.ONLINE -> OnlineScreen(onlineVm, playerVm, onMenu = { scope.launch { drawer.open() } })
                            Dest.SETTINGS -> SettingsScreen(onMenu = { scope.launch { drawer.open() } })
                        }
                    }
                    if (state.current != null) {
                        MiniPlayer(
                            state = state,
                            onClick = { showPlayer = true },
                            onToggle = { playerVm.toggle() },
                            onNext = { playerVm.next() }
                        )
                    }
                }
                SnackbarHost(
                    hostState = snackbar,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 96.dp)
                )
            }
        }

        if (showPlayer && state.current != null) {
            PlayerScreen(state, playerVm, onBack = { showPlayer = false })
        }
    }

    BackHandler(enabled = showPlayer) { showPlayer = false }
}