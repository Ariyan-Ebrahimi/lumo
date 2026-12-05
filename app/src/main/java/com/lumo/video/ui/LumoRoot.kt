package com.lumo.video.ui

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.draw.clip
import com.lumo.video.data.Downloader
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.lumo.video.data.Video
import com.lumo.video.data.VideoRepository
import com.lumo.video.playback.Playback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import com.lumo.video.data.VaultStore
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val all = MutableStateFlow<List<Video>>(emptyList())
    /** The library without vault videos. */
    val videos: StateFlow<List<Video>> = combine(all, VaultStore.hidden) { list, hidden -> list.filterNot { it.id in hidden } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    /** Only vault videos (shown once the vault is unlocked). */
    val vaultVideos: StateFlow<List<Video>> = combine(all, VaultStore.hidden) { list, hidden -> list.filter { it.id in hidden } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val query = MutableStateFlow("")

    fun refresh() {
        viewModelScope.launch {
            all.value = withContext(Dispatchers.IO) { runCatching { VideoRepository.load(getApplication()) }.getOrDefault(emptyList()) }
        }
    }

    fun play(list: List<Video>, index: Int) = Playback.play(list, index)
}

private val tabs = listOf(
    NavTab("videos", "Home", Icons.Outlined.Home, Icons.Filled.Home),
    NavTab("folders", "Folders", Icons.Outlined.Folder, Icons.Filled.Folder),
    NavTab("downloads", "Download", Icons.Outlined.FileDownload, Icons.Filled.FileDownload),
    NavTab("settings", "Settings", Icons.Outlined.Settings, Icons.Filled.Settings),
)

private val videoPermission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_VIDEO else Manifest.permission.READ_EXTERNAL_STORAGE

@Composable
fun LumoRoot(vm: AppViewModel = viewModel()) {
    val context = LocalContext.current
    fun hasAccess() = ContextCompat.checkSelfPermission(context, videoPermission) == PackageManager.PERMISSION_GRANTED
    var granted by remember { mutableStateOf(hasAccess()) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        granted = hasAccess()
        if (granted) vm.refresh()
    }
    val permissions = if (Build.VERSION.SDK_INT >= 33) arrayOf(videoPermission, Manifest.permission.POST_NOTIFICATIONS) else arrayOf(videoPermission)
    LaunchedEffect(Unit) { if (!granted) launcher.launch(permissions) }
    // Pick up new videos (and a permission granted from Settings) whenever the app comes back.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        granted = hasAccess()
        if (granted) vm.refresh()
    }
    val opens by Playback.openRequests.collectAsState()
    // A video opened from another app plays even before library access is granted.
    if (!granted && opens == 0) {
        PermissionScreen(onAllow = { launcher.launch(permissions) })
        return
    }

    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val shares by Downloader.shareRequests.collectAsState()
    LaunchedEffect(opens) { if (opens > 0) nav.navigate("player") { launchSingleTop = true } }
    LaunchedEffect(shares) { if (shares > 0) nav.goTab("downloads") }
    // A finished download is a new video: reload the library so Home, Folders and Profile show it.
    val jobs by Downloader.jobs.collectAsState()
    val doneCount = jobs.count { it.status == com.lumo.video.data.DownloadJob.Status.Done }
    LaunchedEffect(doneCount) { if (doneCount > 0) vm.refresh() }
    val mediaChanges by com.lumo.video.data.MediaActions.changes.collectAsState()
    LaunchedEffect(mediaChanges) { if (mediaChanges > 0) vm.refresh() }

    Box(Modifier.fillMaxSize().background(Surface)) {
        NavHost(
            nav,
            startDestination = "videos",
            modifier = Modifier.fillMaxSize(),
            // Soft page changes: a quick fade with a hint of zoom, never a hard cut.
            enterTransition = { fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 0.97f) },
            exitTransition = { fadeOut(tween(180)) },
            popEnterTransition = { fadeIn(tween(260)) + scaleIn(tween(260), initialScale = 1.03f) },
            popExitTransition = { fadeOut(tween(180)) + scaleOut(tween(180), targetScale = 0.97f) },
        ) {
            val openPlayer = { list: List<Video>, index: Int -> vm.play(list, index); nav.navigate("player") { launchSingleTop = true } }
            val openProfile = { nav.navigate("profile") { launchSingleTop = true } }
            composable("videos") { LibraryScreen(vm, openPlayer, onProfile = openProfile) }
            composable("folders") {
                FoldersScreen(
                    vm,
                    onFolder = { nav.navigate("folder/${Uri.encode(it)}") },
                    onPlaylist = { nav.navigate("playlist/${Uri.encode(it)}") },
                    onPlay = openPlayer,
                )
            }
            composable("downloads") {
                DownloadScreen(
                    onPlay = { uri, _ -> Playback.playUri(uri) },
                    onInstagramLogin = { nav.navigate("instagram") },
                )
            }
            composable("settings") {
                SettingsScreen(onEqualizer = { nav.navigate("equalizer") }, onInstagram = { nav.navigate("instagram") }, onProfile = openProfile, onVault = { nav.navigate("vault") })
            }
            composable("equalizer") { EqualizerPage(onBack = { nav.popBackStack() }) }
            composable("instagram") { InstagramLoginScreen(onDone = { nav.popBackStack() }) }
            composable("folder/{name}") { e ->
                VideoListScreen(vm, folder = e.arguments?.getString("name").orEmpty(), playlist = null, onBack = { nav.popBackStack() }, onPlay = openPlayer)
            }
            composable("playlist/{name}") { e ->
                VideoListScreen(vm, folder = null, playlist = e.arguments?.getString("name").orEmpty(), onBack = { nav.popBackStack() }, onPlay = openPlayer)
            }
            composable("player") { PlayerScreen(onBack = { nav.popBackStack() }, onBrowse = { nav.goTab("videos") }, onEqualizer = { nav.navigate("equalizer") }) }
            composable("profile") { ProfileScreen(vm, onBack = { nav.popBackStack() }, onSettings = { nav.goTab("settings") }, onVault = { nav.navigate("vault") }, onPlay = openPlayer) }
            composable("vault") { VaultScreen(vm, onBack = { nav.popBackStack() }, onPlay = openPlayer) }
        }
        AudioExportChip(Modifier.align(Alignment.TopCenter))
        AnimatedVisibility(
            visible = route in tabs.map { it.route },
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            FloatingNavBar(tabs, route) { nav.goTab(it) }
        }
    }
}

private fun NavHostController.goTab(route: String) = navigate(route) {
    popUpTo("videos") { saveState = true }
    launchSingleTop = true
    restoreState = true
}

@Composable
private fun PermissionScreen(onAllow: () -> Unit) {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxSize().background(Surface).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        LumoMark(
            Modifier
                .size(96.dp)
                .border(1.dp, Border, RoundedCornerShape(24.dp))
                .padding(12.dp),
        )
        Spacer(Modifier.height(24.dp))
        Text("Your videos, beautifully played", color = OnSurface, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text("Lumo needs access to the videos on this phone to build your library.", color = Muted, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        Button(onClick = onAllow, colors = ButtonDefaults.buttonColors(containerColor = Gold, contentColor = OnGold)) {
            Text("Allow access", fontWeight = FontWeight.Bold)
        }
        // After "Don't ask again" the dialog no longer shows, so offer the system page too.
        TextButton(onClick = {
            context.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
        }) { Text("Open app settings", color = Muted) }
    }
}

/** Progress / result of "Save as audio", floating at the top of every screen. */
@Composable
private fun AudioExportChip(modifier: Modifier) {
    val state by com.lumo.video.data.AudioExport.state.collectAsState()
    LaunchedEffect(state?.done, state?.error) {
        if (state?.done == true || state?.error != null) {
            kotlinx.coroutines.delay(4_000)
            com.lumo.video.data.AudioExport.dismiss()
        }
    }
    AnimatedVisibility(state != null, enter = slideInVertically { -it } + fadeIn(), exit = slideOutVertically { -it } + fadeOut(), modifier = modifier) {
        val s = state ?: return@AnimatedVisibility
        androidx.compose.foundation.layout.Row(
            Modifier
                .statusBarsPadding()
                .padding(top = 8.dp, start = 16.dp, end = 16.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(Container)
                .border(1.dp, Border, androidx.compose.foundation.shape.CircleShape)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when {
                s.error != null -> Text("Audio not saved: ${s.error}", color = DangerColor, fontSize = 13.sp)
                s.done -> Text("Saved to Music/Lumo ✓", color = Gold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                else -> {
                    androidx.compose.material3.CircularProgressIndicator(progress = { s.progress }, color = Gold, trackColor = ContainerHigh, strokeWidth = 3.dp, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(10.dp))
                    Text("Saving audio… ${(s.progress * 100).toInt()}%", color = OnSurface, fontSize = 13.sp)
                }
            }
        }
    }
}
