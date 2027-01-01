package com.cypherab01.laminar.ui

import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.cypherab01.laminar.RemovedItem
import com.cypherab01.laminar.data.AppEntry
import com.cypherab01.laminar.data.Zone
import com.cypherab01.laminar.ui.theme.LocalLaminarColors
import com.cypherab01.laminar.ui.theme.Motion
import com.cypherab01.laminar.ui.theme.Radii
import com.cypherab01.laminar.ui.theme.glass
import com.cypherab01.laminar.ui.theme.pressable
import kotlinx.coroutines.delay

/** How long the "Removed … · Undo" toast stays up. */
private const val UNDO_MS = 4000L

/**
 * Glass toast at the top of the screen (where the Remove pill was) after something was dragged
 * onto Remove: `Removed YouTube from home · Undo`. Springs in, leaves by itself after [UNDO_MS].
 * Only a `graphicsLayer` animation; nothing on home recomposes.
 */
@Composable
fun UndoToast(removed: RemovedItem?, onUndo: () -> Unit, onTimeout: (Long) -> Unit) {
    val colors = LocalLaminarColors.current
    // Keep the last item so the toast can animate out after it clears.
    var shown by remember { mutableStateOf<RemovedItem?>(null) }
    if (removed != null) shown = removed
    val progress = remember { Animatable(0f) }
    LaunchedEffect(removed?.id) {
        if (removed == null) {
            progress.animateTo(0f, Motion.smooth)
        } else {
            progress.animateTo(1f, Motion.smooth)
            delay(UNDO_MS)
            onTimeout(removed.id)
        }
    }
    val item = shown ?: return
    if (removed == null && progress.value == 0f) return
    Box(Modifier.fillMaxSize().statusBarsPadding().padding(top = 12.dp), contentAlignment = Alignment.TopCenter) {
        Row(
            Modifier
                .graphicsLayer {
                    val p = progress.value
                    alpha = p.coerceIn(0f, 1f)
                    translationY = (1f - p) * -24.dp.toPx()
                    scaleX = 0.92f + 0.08f * p
                    scaleY = 0.92f + 0.08f * p
                }
                .widthIn(max = 420.dp)
                .padding(horizontal = 20.dp)
                .glass(colors, Radii.pill)
                .padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val where = if (item.zone == Zone.HOME) "home" else "the dock"
            Text(
                "Removed ${item.label} from $where",
                color = colors.content,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.padding(start = 10.dp))
            Text(
                "Undo",
                color = colors.accent,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .pressable(onClick = onUndo)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
    }
}

/**
 * Small iOS-alert-style confirm before uninstalling: app icon, `Uninstall YouTube?`, what it
 * means, and Cancel / Uninstall. Android then shows its own final confirmation (it always does
 * for an app that isn't the device owner), so this one is about not uninstalling by a slip of the drag.
 */
@Composable
fun UninstallDialog(app: AppEntry, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.widthIn(max = 320.dp),
        ) {
            Column(
                Modifier.padding(start = 22.dp, end = 22.dp, top = 24.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AppIcon(app, 56.dp)
                Spacer(Modifier.height(14.dp))
                Text(
                    "Uninstall ${app.label}?",
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "The app and its data will be removed from this phone.",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DialogPill("Cancel", MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                        MaterialTheme.colorScheme.onSurface, Modifier.weight(1f), onDismiss)
                    DialogPill("Uninstall", MaterialTheme.colorScheme.error, Color.White, Modifier.weight(1f), onConfirm)
                }
            }
        }
    }
}

/** The Google search bar needs the Google app, which some people remove or disable. */
@Composable
fun GoogleMissingDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.widthIn(max = 320.dp),
        ) {
            Column(
                Modifier.padding(start = 22.dp, end = 22.dp, top = 24.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Google app not installed", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                Text(
                    "The search bar opens the Google app, which is missing or turned off on this phone. " +
                        "Install or enable it, then try again.",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(20.dp))
                DialogPill("OK", MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                    MaterialTheme.colorScheme.onSurface, Modifier.fillMaxWidth(), onDismiss)
            }
        }
    }
}

@Composable
private fun DialogPill(text: String, fill: Color, content: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .pressable(onClick = onClick)
            .background(fill, Radii.pill)
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = content, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
