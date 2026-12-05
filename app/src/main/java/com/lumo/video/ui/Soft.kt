package com.lumo.video.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// The "soft" feel: everything tappable gives a little spring and a light haptic tick.

/** Click that sinks slightly on press and springs back, with a gentle haptic. */
fun Modifier.softClick(scaleTo: Float = 0.96f, haptic: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) scaleTo else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "press")
    val haptics = LocalHapticFeedback.current
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = interaction, indication = null) {
            if (haptic) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

/** Big friendly title at the top of a tab, with an optional row of actions on the right. */
@Composable
fun ScreenHeader(title: String, subtitle: String? = null, inset: Dp = 20.dp, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = inset, end = 12.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            if (subtitle != null) Text(subtitle, color = Muted, fontSize = 14.sp)
            Text(title, color = OnSurface, fontSize = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
        }
        actions()
    }
}

/** Round icon button with a soft glass background. */
@Composable
fun SoftIconButton(icon: ImageVector, description: String, tint: Color = OnSurface, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Container)
            .border(1.dp, Border, CircleShape)
            .softClick(scaleTo = 0.9f, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = tint, modifier = Modifier.size(22.dp))
    }
}

data class NavTab(val route: String, val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

/** Floating pill navigation: the selected tab grows into a gold capsule with its name. */
@Composable
fun FloatingNavBar(tabs: List<NavTab>, selected: String?, onSelect: (String) -> Unit) {
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
        Row(
            Modifier
                .shadow(24.dp, CircleShape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(CircleShape)
                .background(Container.copy(alpha = 0.96f))
                .border(1.dp, Border, CircleShape)
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEach { tab ->
                val active = tab.route == selected
                val bg by animateColorAsState(if (active) Gold else Color.Transparent, label = "tabBg")
                val fg by animateColorAsState(if (active) OnGold else Muted, label = "tabFg")
                Row(
                    Modifier
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(bg)
                        .softClick(scaleTo = 0.92f) { if (!active) onSelect(tab.route) }
                        .padding(horizontal = if (active) 18.dp else 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(if (active) tab.selectedIcon else tab.icon, tab.label, tint = fg, modifier = Modifier.size(22.dp))
                    if (active) {
                        Spacer(Modifier.width(8.dp))
                        Text(tab.label, color = fg, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/** Pill-shaped section label used across Settings and Profile. */
@Composable
fun GroupLabel(text: String) {
    Text(text.uppercase(), color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, modifier = Modifier.padding(start = 6.dp, top = 8.dp, bottom = 2.dp))
}

/** Rounded group of rows, like iOS/One UI settings cards. */
@Composable
fun SoftGroup(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Container).border(1.dp, BorderSubtle, RoundedCornerShape(22.dp)).padding(vertical = 4.dp),
    ) { content() }
}
