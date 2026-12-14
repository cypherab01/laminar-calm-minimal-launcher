package com.cypherab01.laminar.ui.gate

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cypherab01.laminar.data.AppEntry
import com.cypherab01.laminar.ui.AppIcon
import com.cypherab01.laminar.ui.theme.Retro
import com.cypherab01.laminar.util.Format
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

private const val CODE_LENGTH = 4

private fun newCode(): String = (1..CODE_LENGTH).joinToString("") { Random.nextInt(10).toString() }

/** "A short pause before the rest." — type the shown code to open a gated app. */
@Composable
fun CodeGateScreen(app: AppEntry, usageTodayMs: Long, onPass: () -> Unit, onDismiss: () -> Unit) {
    var code by remember { mutableStateOf(newCode()) }
    var typed by remember { mutableStateOf("") }
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    // The system keyboard never belongs on this screen (it may still be up from search).
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    LaunchedEffect(Unit) {
        keyboard?.hide()
        focusManager.clearFocus(force = true)
    }

    fun press(key: String) {
        when (key) {
            "CLR" -> typed = ""
            "DEL" -> typed = typed.dropLast(1)
            else -> if (typed.length < CODE_LENGTH) typed += key
        }
        if (typed.length == CODE_LENGTH) {
            if (typed == code) {
                onPass()
            } else {
                scope.launch {
                    shake.animateTo(0f, keyframes {
                        durationMillis = 360
                        -18f at 60; 18f at 120; -12f at 180; 12f at 240; -6f at 300
                    })
                    typed = ""
                    code = newCode()
                }
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Retro.Mustard)
            .pointerInput(Unit) { detectTapGestures { } } // swallow touches meant for the home screen below
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(16.dp))
            Text("THE CODE SCREEN", fontFamily = Retro.Mono, fontSize = 11.sp, letterSpacing = 3.sp, color = Retro.Brown)
            Spacer(Modifier.height(10.dp))
            Text(
                "A short pause\nbefore the rest.",
                fontFamily = Retro.Serif,
                fontSize = 34.sp,
                lineHeight = 38.sp,
                textAlign = TextAlign.Center,
                color = Retro.Brown,
            )
            Spacer(Modifier.height(24.dp))

            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Retro.Brown)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AppIcon(app, 40.dp)
                Spacer(Modifier.height(6.dp))
                Text(app.label, fontFamily = Retro.Mono, fontSize = 14.sp, color = Retro.Cream)
                Text("${Format.duration(usageTodayMs)} today", fontFamily = Retro.Mono, fontSize = 11.sp,
                    color = Retro.Cream.copy(alpha = 0.55f))

                Spacer(Modifier.weight(1f))

                Text("TYPE THIS CODE", fontFamily = Retro.Mono, fontSize = 10.sp, letterSpacing = 2.sp,
                    color = Retro.Cream.copy(alpha = 0.6f))
                Spacer(Modifier.height(6.dp))
                Text(
                    code.toCharArray().joinToString(" "),
                    fontFamily = Retro.Mono,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Retro.Brown,
                    modifier = Modifier
                        .background(Retro.Mustard, RoundedCornerShape(4.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                )
                Spacer(Modifier.height(20.dp))
                Row(
                    Modifier.offset { IntOffset(shake.value.roundToInt(), 0) },
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    repeat(CODE_LENGTH) { i ->
                        Box(
                            Modifier
                                .width(34.dp)
                                .height(40.dp)
                                .drawBehind {
                                    drawLine(
                                        Retro.Mustard,
                                        Offset(0f, size.height),
                                        Offset(size.width, size.height),
                                        strokeWidth = 2.dp.toPx(),
                                    )
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(typed.getOrNull(i)?.toString() ?: "", fontFamily = Retro.Mono, fontSize = 24.sp,
                                color = Retro.Cream)
                        }
                    }
                }

                Spacer(Modifier.weight(1f))
                Keypad(::press)
                Spacer(Modifier.height(14.dp))
                Text(
                    "NOT NOW",
                    fontFamily = Retro.Mono,
                    fontSize = 12.sp,
                    letterSpacing = 2.sp,
                    color = Retro.Mustard,
                    modifier = Modifier
                        .align(Alignment.Start)
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(onClick = onDismiss)
                        .drawBehind {
                            drawLine(Retro.Mustard, Offset(0f, size.height), Offset(size.width, size.height), 2.dp.toPx())
                        }
                        .padding(vertical = 6.dp),
                )
            }
        }
    }
}

private val KEYS = listOf(
    listOf("1" to "", "2" to "ABC", "3" to "DEF"),
    listOf("4" to "GHI", "5" to "JKL", "6" to "MNO"),
    listOf("7" to "PQRS", "8" to "TUV", "9" to "WXYZ"),
    listOf("CLR" to "", "0" to "", "DEL" to ""),
)

@Composable
private fun Keypad(onKey: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        KEYS.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (key, letters) ->
                    Column(
                        Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .border(1.dp, Retro.Mustard.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                            .clickable { onKey(key) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        when (key) {
                            "DEL" -> Icon(Icons.AutoMirrored.Outlined.Backspace, "Delete", tint = Retro.Cream,
                                modifier = Modifier.size(20.dp))
                            else -> {
                                Text(key, fontFamily = Retro.Mono, fontSize = if (key == "CLR") 12.sp else 18.sp,
                                    color = Retro.Cream)
                                if (letters.isNotEmpty()) {
                                    Text(letters, fontFamily = Retro.Mono, fontSize = 8.sp, letterSpacing = 1.sp,
                                        color = Retro.Cream.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
