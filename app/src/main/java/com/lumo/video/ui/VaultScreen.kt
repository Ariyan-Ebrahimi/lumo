package com.lumo.video.ui

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.lumo.video.data.Video
import com.lumo.video.data.VaultStore
import com.lumo.video.data.WatchStore
import com.lumo.video.data.formatTime
import kotlinx.coroutines.launch

@Composable
fun VaultScreen(vm: AppViewModel, onBack: () -> Unit, onPlay: (List<Video>, Int) -> Unit) {
    val unlocked by VaultStore.unlocked.collectAsState()
    Column(Modifier.fillMaxSize().background(Surface)) {
        SubPageHeader("Private vault", onBack)
        when {
            !VaultStore.hasPin -> CreatePin()
            !unlocked -> UnlockVault()
            else -> VaultContent(vm, onPlay)
        }
    }
}

@Composable
private fun CreatePin() {
    var first by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    PinPad(
        title = if (first == null) "Choose a 4-digit PIN" else "Enter it again",
        subtitle = message ?: "Videos you move here are hidden from Lumo until you unlock the vault.",
        error = message != null,
    ) { pin ->
        val chosen = first
        when {
            chosen == null -> { first = pin; message = null }
            chosen == pin -> VaultStore.setPin(pin)
            else -> { first = null; message = "PINs didn't match. Try again." }
        }
    }
}

@Composable
private fun UnlockVault() {
    val context = LocalContext.current
    var wrong by remember { mutableStateOf(false) }
    val canBiometric = remember { BiometricManager.from(context).canAuthenticate(BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS }
    fun askBiometric() {
        val activity = context as? FragmentActivity ?: return
        val prompt = BiometricPrompt(activity, ContextCompat.getMainExecutor(context), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = VaultStore.unlockWithBiometric()
        })
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder().setTitle("Unlock vault").setNegativeButtonText("Use PIN").setAllowedAuthenticators(BIOMETRIC_WEAK).build(),
        )
    }
    LaunchedEffect(Unit) { if (canBiometric) askBiometric() }
    PinPad(
        title = "Enter your PIN",
        subtitle = if (wrong) "Wrong PIN" else "Your hidden videos are locked",
        error = wrong,
        extra = if (canBiometric) ({ IconButton(onClick = ::askBiometric) { Icon(Icons.Filled.Fingerprint, "Use fingerprint", tint = Gold, modifier = Modifier.size(30.dp)) } }) else null,
    ) { pin -> wrong = !VaultStore.tryPin(pin) }
}

/** Four dots and a number pad; shakes on a wrong entry. */
@Composable
private fun PinPad(title: String, subtitle: String, error: Boolean, extra: (@Composable () -> Unit)? = null, onPin: (String) -> Unit) {
    var digits by remember { mutableStateOf("") }
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(error, subtitle) {
        if (error) {
            digits = ""
            for (x in listOf(18f, -14f, 10f, -6f, 0f)) shake.animateTo(x)
        }
    }
    fun press(d: String) {
        if (digits.length >= 4) return
        digits += d
        if (digits.length == 4) {
            val pin = digits
            scope.launch {
                kotlinx.coroutines.delay(120)
                digits = ""
                onPin(pin)
            }
        }
    }
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(12.dp))
        Box(Modifier.size(84.dp).clip(CircleShape).background(Gold.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Lock, null, tint = Gold, modifier = Modifier.size(38.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text(title, color = OnSurface, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = if (error) DangerColor else Muted, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(26.dp))
        Row(Modifier.offset(x = shake.value.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            repeat(4) { i ->
                Box(Modifier.size(16.dp).clip(CircleShape).background(if (i < digits.length) Gold else ContainerHigh).border(1.dp, Border, CircleShape))
            }
        }
        Spacer(Modifier.weight(1f))
        listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("bio", "0", "del")).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { key ->
                    Box(Modifier.size(74.dp), contentAlignment = Alignment.Center) {
                        when (key) {
                            "bio" -> extra?.invoke()
                            "del" -> IconButton(onClick = { digits = digits.dropLast(1) }) { Icon(Icons.AutoMirrored.Filled.Backspace, "Delete", tint = OnSurface) }
                            else -> Box(
                                Modifier.size(74.dp).clip(CircleShape).background(Container).border(1.dp, BorderSubtle, CircleShape).softClick(scaleTo = 0.9f) { press(key) },
                                contentAlignment = Alignment.Center,
                            ) { Text(key, color = OnSurface, fontSize = 26.sp, fontWeight = FontWeight.SemiBold) }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun VaultContent(vm: AppViewModel, onPlay: (List<Video>, Int) -> Unit) {
    val videos by vm.vaultVideos.collectAsState()
    val progress by WatchStore.progress.collectAsState()
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.LockOpen, null, tint = Gold, modifier = Modifier.size(18.dp))
                Text(
                    "Unlocked · locks again when you leave Lumo",
                    color = Muted, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp).weight(1f),
                )
                Text("Lock", color = Gold, fontWeight = FontWeight.Bold, modifier = Modifier.softClick { VaultStore.lock() }.padding(8.dp))
            }
        }
        if (videos.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.fillMaxWidth().padding(top = 60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.VisibilityOff, null, tint = Muted, modifier = Modifier.size(44.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("The vault is empty", color = OnSurface, fontWeight = FontWeight.SemiBold)
                    Text("Choose \"Move to vault\" from any video's ⋮ menu", color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
                }
            }
        }
        itemsIndexed(videos, key = { _, v -> v.id }) { index, video ->
            VideoCard(video, progress[video.id], formatTime(video.durationMs), { onPlay(videos, index) }) {
                var open by remember { mutableStateOf(false) }
                Box {
                    IconButton(onClick = { open = true }, modifier = Modifier.size(32.dp)) { Icon(Icons.Filled.LockOpen, "Remove from vault", tint = Muted, modifier = Modifier.size(18.dp)) }
                    DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = Container) {
                        DropdownMenuItem(text = { Text("Remove from vault") }, leadingIcon = { Icon(Icons.Filled.LockOpen, null) }, onClick = { open = false; VaultStore.unhide(video.id) })
                    }
                }
            }
        }
    }
}
