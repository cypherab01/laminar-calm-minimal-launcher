package com.cypherab01.launcher.ui.setup

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cypherab01.launcher.PermissionStatus
import com.cypherab01.launcher.ui.theme.LocalLaminarColors
import com.cypherab01.launcher.ui.theme.Radii
import com.cypherab01.launcher.ui.theme.glass

/**
 * First-run guide: one permission per screen, explained in plain words. Steps that are
 * already granted are skipped, and the guide moves on by itself when the user returns from
 * a system settings page with the permission granted.
 */
@Composable
fun OnboardingScreen(status: PermissionStatus, actions: PermissionActions, onFinish: () -> Unit) {
    val colors = LocalLaminarColors.current
    var started by remember { mutableStateOf(false) }
    var skipped by remember { mutableStateOf(emptySet<String>()) }
    val current = PERMISSION_STEPS.firstOrNull { !it.granted(status) && it.id !in skipped }
    val grantedCount = PERMISSION_STEPS.count { it.granted(status) }

    Box(
        Modifier
            .fillMaxSize()
            .background(colors.overlayScrim)
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
    ) {
        AnimatedContent(
            targetState = if (!started) "welcome" else current?.id ?: "done",
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "onboarding",
            modifier = Modifier.align(Alignment.Center),
        ) { stepId ->
            when (stepId) {
                "welcome" -> StepCard(
                    title = "Welcome to Laminar",
                    body = "A calm home screen. Let's switch on a few things so every widget works — it takes about a minute, and you can skip anything.",
                    icon = null,
                    progress = null,
                    primary = "Get started" to { started = true },
                    secondary = "Skip setup" to onFinish,
                )
                "done" -> StepCard(
                    title = "You're all set",
                    body = if (grantedCount == PERMISSION_STEPS.size) {
                        "Everything is enabled. Swipe up to search, drag the letters on the right to browse apps, double-tap to lock."
                    } else {
                        "You can enable the rest any time from Settings (long-press the home screen). Swipe up to search, drag the letters on the right to browse apps."
                    },
                    icon = Icons.Outlined.CheckCircle,
                    progress = null,
                    primary = "Start" to onFinish,
                    secondary = null,
                )
                else -> {
                    val step = PERMISSION_STEPS.first { it.id == stepId }
                    StepCard(
                        title = step.title,
                        body = step.why,
                        icon = step.icon,
                        progress = "${PERMISSION_STEPS.indexOf(step) + 1} of ${PERMISSION_STEPS.size}",
                        primary = "Allow" to step.request(actions),
                        secondary = "Not now" to { skipped = skipped + step.id },
                    )
                }
            }
        }
    }
}

@Composable
private fun StepCard(
    title: String,
    body: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    progress: String?,
    primary: Pair<String, () -> Unit>,
    secondary: Pair<String, () -> Unit>?,
) {
    val colors = LocalLaminarColors.current
    Column(
        Modifier
            .fillMaxWidth()
            .glass(colors, Radii.sheet)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (progress != null) {
            Text(progress, color = colors.muted, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(16.dp))
        }
        if (icon != null) {
            Box(
                Modifier.size(64.dp).glass(colors, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, null, tint = colors.content, modifier = Modifier.size(30.dp)) }
            Spacer(Modifier.height(18.dp))
        }
        Text(title, color = colors.content, fontSize = 26.sp, fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center, lineHeight = 30.sp)
        Spacer(Modifier.height(10.dp))
        Text(body, color = colors.muted, fontSize = 16.sp, textAlign = TextAlign.Center, lineHeight = 22.sp)
        Spacer(Modifier.height(26.dp))
        PillButton(primary.first, filled = true, onClick = primary.second)
        if (secondary != null) {
            Spacer(Modifier.height(8.dp))
            PillButton(secondary.first, filled = false, onClick = secondary.second)
        }
    }
}

@Composable
fun PillButton(text: String, filled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = LocalLaminarColors.current
    Row(
        modifier
            .fillMaxWidth()
            .clip(Radii.pill)
            .then(if (filled) Modifier.background(colors.selected) else Modifier)
            .clickable(onClick = onClick)
            .heightIn(min = 50.dp)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            color = if (filled) colors.onSelected else colors.content,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
