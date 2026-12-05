package com.lumo.video.ui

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumo.video.data.AppSettings
import com.lumo.video.data.Downloader
import org.videolan.libvlc.MediaPlayer

@Composable
fun SettingsScreen(onEqualizer: () -> Unit, onInstagram: () -> Unit, onProfile: () -> Unit, onVault: () -> Unit) {
    val context = LocalContext.current
    val s by AppSettings.state.collectAsState()
    val igLoggedIn by Downloader.instagramLoggedIn.collectAsState()
    var editing by remember { mutableStateOf<String?>(null) }
    val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty() }
    val presetName = remember(s.eqPreset) { runCatching { MediaPlayer.Equalizer.getPresetName(s.eqPreset) }.getOrNull() ?: "Custom" }

    Column(Modifier.fillMaxSize().background(Surface).verticalScroll(rememberScrollState())) {
        ScreenHeader("Settings") { SoftIconButton(Icons.Filled.Person, "Profile", onClick = onProfile) }
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 120.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            GroupLabel("Sound")
            SoftGroup {
                SoftLinkRow(Icons.Filled.GraphicEq, "Equalizer", if (s.eqEnabled) presetName else "Off", onClick = onEqualizer)
                SoftSwitchRow(Icons.Filled.NightsStay, "Night mode", "Quieter explosions, clearer voices", s.nightMode) { on -> AppSettings.update { it.copy(nightMode = on) } }
            }

            GroupLabel("Playback")
            SoftGroup {
                SoftSwitchRow(Icons.Filled.Headphones, "Background playback", "Keep listening when you leave the app", s.backgroundPlay) { on -> AppSettings.update { it.copy(backgroundPlay = on) } }
                SoftSwitchRow(Icons.Filled.TouchApp, "Gestures", "Swipe for volume, brightness and seeking", s.gestures) { on -> AppSettings.update { it.copy(gestures = on) } }
                SoftChoiceRow(Icons.Filled.FastForward, "Seek step", listOf(5, 10, 15, 30).map { "${it}s" }, listOf(5, 10, 15, 30).indexOf(s.seekStepSec).coerceAtLeast(0)) { i ->
                    AppSettings.update { it.copy(seekStepSec = listOf(5, 10, 15, 30)[i]) }
                }
                SoftSwitchRow(Icons.Filled.Replay10, "Seek buttons", "Show skip back / forward next to play", s.showSeekButtons) { on -> AppSettings.update { it.copy(showSeekButtons = on) } }
                SoftSwitchRow(Icons.Filled.SkipNext, "Previous / next buttons", "Show them when playing a list", s.showPrevNext) { on -> AppSettings.update { it.copy(showPrevNext = on) } }
                SoftSwitchRow(Icons.Filled.Bolt, "Hardware acceleration", "Smoother, cooler playback", s.hwAccel) { on -> AppSettings.update { it.copy(hwAccel = on) } }
            }

            GroupLabel("Subtitles")
            SoftGroup {
                SoftChoiceRow(Icons.Filled.Subtitles, "Text size", listOf("Small", "Medium", "Large"), s.subtitleSize) { i -> AppSettings.update { it.copy(subtitleSize = i) } }
                SoftLinkRow(Icons.Filled.Language, "Download language", s.subtitleLanguage.uppercase()) { editing = "lang" }
                SoftLinkRow(Icons.Filled.Key, "OpenSubtitles key", if (s.openSubtitlesKey.isBlank()) "Not set" else "Saved") { editing = "key" }
            }

            GroupLabel("Privacy")
            SoftGroup {
                SoftLinkRow(Icons.Filled.Lock, "Private vault", "Hidden videos, PIN or fingerprint", onClick = onVault)
            }

            GroupLabel("Downloads")
            SoftGroup {
                SoftLinkRow(Icons.Filled.PhotoCamera, "Instagram account", if (igLoggedIn) "Signed in" else "Not signed in", onClick = onInstagram)
            }

            GroupLabel("About")
            SoftGroup {
                SoftLinkRow(Icons.Filled.Info, "Lumo", "Version $version · plays with VLC's engine", showArrow = false) {}
            }
        }
    }

    when (editing) {
        "lang" -> TextSettingDialog("Subtitle language", "Two-letter code, like en, fa, tr", s.subtitleLanguage, onDismiss = { editing = null }) { v -> AppSettings.update { it.copy(subtitleLanguage = v.lowercase()) } }
        "key" -> TextSettingDialog("OpenSubtitles key", "From opensubtitles.com → API Consumers", s.openSubtitlesKey, onDismiss = { editing = null }) { v -> AppSettings.update { it.copy(openSubtitlesKey = v) } }
    }
}

@Composable
private fun TextSettingDialog(title: String, hint: String, initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Container,
        shape = RoundedCornerShape(28.dp),
        title = { Text(title) },
        text = {
            Column {
                Text(hint, color = Muted, fontSize = 13.sp)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value, { value = it }, singleLine = true, shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Gold, cursorColor = Gold),
                )
            }
        },
        confirmButton = { TextButton(onClick = { onSave(value.trim()); onDismiss() }) { Text("Save", color = Gold, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Muted) } },
    )
}

@Composable
fun SubPageHeader(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        SoftIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Back", onClick = onBack)
        Text(title, color = OnSurface, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 14.dp))
    }
}

@Composable
private fun RowBase(icon: ImageVector, title: String, subtitle: String?, onClick: (() -> Unit)?, trailing: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.softClick(scaleTo = 0.98f, onClick = onClick) else Modifier).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Gold.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Gold, modifier = Modifier.size(20.dp))
        }
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(title, color = OnSurface, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) Text(subtitle, color = Muted, fontSize = 12.sp, maxLines = 2)
        }
        trailing()
    }
}

@Composable
fun SoftSwitchRow(icon: ImageVector, title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    RowBase(icon, title, subtitle, onClick = { onChange(!checked) }) { LumoSwitch(checked, onChange) }
}

@Composable
fun SoftLinkRow(icon: ImageVector, title: String, value: String?, showArrow: Boolean = true, onClick: () -> Unit) {
    RowBase(icon, title, value, onClick = onClick) {
        if (showArrow) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Muted)
    }
}

/** A row with a small segmented choice under the title. */
@Composable
fun SoftChoiceRow(icon: ImageVector, title: String, options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.padding(bottom = 6.dp)) {
        RowBase(icon, title, null, onClick = null) {}
        Row(
            Modifier.fillMaxWidth().padding(start = 68.dp, end = 16.dp).clip(CircleShape).background(Surface).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            options.forEachIndexed { i, label ->
                val on = i == selected
                Text(
                    label,
                    color = if (on) OnGold else OnSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).clip(CircleShape).background(if (on) Gold else Surface).softClick(scaleTo = 0.94f) { onSelect(i) }.padding(vertical = 8.dp),
                )
            }
        }
    }
}
