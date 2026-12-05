package com.lumo.video.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsInputComponent
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumo.video.data.AppSettings
import com.lumo.video.data.Eq
import com.lumo.video.data.Settings
import org.videolan.libvlc.MediaPlayer
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.PaddingValues
import kotlin.math.roundToInt

/** Settings → Equalizer: VLC's equalizer plus Android's sound enhancers. */
@Composable
fun EqualizerPage(onBack: () -> Unit) {
    val s by AppSettings.state.collectAsState()
    Column(Modifier.fillMaxSize().background(Surface)) {
        SubPageHeader("Equalizer", onBack)
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            EqualizerControls(s)
            GroupLabel("Sound enhancers")
            SoftGroup {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(Icons.Filled.Speaker, size = 36.dp)
                        Text("Bass boost", color = OnSurface, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f).padding(start = 12.dp))
                        Text("${(s.bassBoost * 100).roundToInt()}%", color = Gold, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = s.bassBoost,
                        onValueChange = { v -> AppSettings.update { it.copy(bassBoost = v) } },
                        colors = SliderDefaults.colors(thumbColor = Color(0xFFFFD893), activeTrackColor = Gold, inactiveTrackColor = ContainerHigh),
                    )
                }
                SoftSwitchRow(Icons.Filled.RecordVoiceOver, "Vocal clarity", "Makes speech clearer", s.vocalClarity) { on -> AppSettings.update { it.copy(vocalClarity = on) } }
                SoftSwitchRow(Icons.Filled.SurroundSound, "Virtual surround", "Wider sound, best with headphones", s.surround) { on -> AppSettings.update { it.copy(surround = on) } }
            }
        }
    }
}

/** VLC's equalizer: on/off, VLC's presets, preamp and ten bands. Used here and in the player. */
@Composable
fun EqualizerControls(s: Settings, compact: Boolean = false) {
    val presets = remember { (0 until MediaPlayer.Equalizer.getPresetCount()).map { MediaPlayer.Equalizer.getPresetName(it) } }
    fun loadPreset(i: Int) {
        val eq = MediaPlayer.Equalizer.createFromPreset(i)
        AppSettings.update { it.copy(eqEnabled = true, eqPreset = i, preamp = eq.preAmp, bands = List(Eq.BANDS) { b -> eq.getAmp(b) }) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 16.dp)) {
        SectionCard(padding = PaddingValues(if (compact) 12.dp else 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(Icons.Filled.GraphicEq, size = if (compact) 40.dp else 52.dp)
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text("Equalizer", color = OnSurface, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    Text(
                        if (!s.eqEnabled) "Off" else presets.getOrNull(s.eqPreset) ?: "Custom",
                        color = Muted,
                        fontSize = 13.sp,
                    )
                }
                LumoSwitch(s.eqEnabled) { on -> AppSettings.update { it.copy(eqEnabled = on) } }
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(presets.size) { i -> LumoChip(presets[i], s.eqEnabled && s.eqPreset == i, filled = false, onClick = { loadPreset(i) }) }
        }
        SectionCard(Modifier.alpha(if (s.eqEnabled) 1f else 0.55f), padding = PaddingValues(if (compact) 12.dp else 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Frequency Tuning", color = OnSurface, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f))
                Text(
                    "Reset",
                    color = Gold,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable { loadPreset(0) }.padding(6.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                BandSlider(s.preamp, "Pre", if (compact) 140.dp else 170.dp) { g -> AppSettings.update { it.copy(preamp = g, eqEnabled = true, eqPreset = Eq.CUSTOM) } }
                Box(Modifier.width(1.dp).height(if (compact) 140.dp else 170.dp).background(Border))
                s.bands.forEachIndexed { i, gain ->
                    BandSlider(gain, Eq.LABELS[i], if (compact) 140.dp else 170.dp) { g ->
                        AppSettings.update { it.copy(bands = it.bands.toMutableList().also { b -> b[i] = g }, eqPreset = Eq.CUSTOM, eqEnabled = true) }
                    }
                }
            }
        }
    }
}

/** One vertical EQ band, ±[Eq.MAX_DB], dragged or tapped. */
@Composable
private fun BandSlider(gainDb: Float, label: String, trackHeight: androidx.compose.ui.unit.Dp, onChange: (Float) -> Unit) {
    val max = Eq.MAX_DB
    val fraction = ((gainDb + max) / (2 * max)).coerceIn(0f, 1f)
    fun fromY(y: Float, heightPx: Float) = (((1f - (y / heightPx).coerceIn(0f, 1f)) * 2 * max) - max).roundToInt().toFloat()

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(26.dp)) {
        Text("${gainDb.roundToInt()}", color = OnSurface, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        Spacer(Modifier.height(6.dp))
        Box(
            Modifier
                .width(26.dp)
                .height(trackHeight)
                .pointerInput(Unit) { detectTapGestures { onChange(fromY(it.y, size.height.toFloat())) } }
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        onChange(fromY(change.position.y, size.height.toFloat()))
                    }
                },
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(Modifier.width(8.dp).height(trackHeight).clip(CircleShape).background(Canvas))
            Box(Modifier.width(8.dp).height(trackHeight * fraction).clip(CircleShape).background(Brush.verticalGradient(listOf(Gold, Ochre))))
            Box(
                Modifier
                    .offset(y = -(trackHeight - 16.dp) * fraction)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(if (gainDb == 0f) OnSurface else Color(0xFFFFD893)),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(label, color = Muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
