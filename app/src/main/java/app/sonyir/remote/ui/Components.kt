package app.sonyir.remote.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import app.sonyir.remote.ir.SonyCommand

/** What a key needs from the screen: press/release callbacks and whether to vibrate. */
class KeyHandler(
    val down: (SonyCommand) -> Unit,
    val up: () -> Unit,
    val haptics: Boolean,
)

/**
 * A remote key that fires on finger-down (no click delay), vibrates, shrinks slightly while held
 * and reports release so repeatable keys can stop repeating.
 */
@Composable
fun CommandKey(
    command: SonyCommand,
    handler: KeyHandler,
    modifier: Modifier = Modifier,
    label: String = command.glyph,
    container: Color = RemoteColors.Key,
    pressedContainer: Color = RemoteColors.KeyPressed,
    contentColor: Color = Color.White,
    shape: Shape = RoundedCornerShape(18.dp),
    fontSize: TextUnit = 15.sp,
) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, label = "keyScale")
    val bg by animateColorAsState(if (pressed) pressedContainer else container, label = "keyColor")
    val view = LocalView.current
    val currentHandler by rememberUpdatedState(handler)
    val currentCommand by rememberUpdatedState(command)

    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(bg)
            .semantics {
                role = Role.Button
                contentDescription = command.label
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        if (currentHandler.haptics) view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        currentHandler.down(currentCommand)
                        try {
                            tryAwaitRelease()
                        } finally {
                            pressed = false
                            currentHandler.up()
                        }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = contentColor,
            fontSize = fontSize,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        modifier = modifier,
        color = RemoteColors.Muted,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.2.sp,
    )
}
