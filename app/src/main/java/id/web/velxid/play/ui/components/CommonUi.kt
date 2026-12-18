package id.web.velxid.play.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.web.velxid.play.data.ControlItem
import id.web.velxid.play.data.ControlKind
import id.web.velxid.play.ui.theme.VelxidColors

@Composable
fun rememberHapticTrigger(enabled: Boolean): () -> Unit {
    val view = LocalView.current
    return {
        if (enabled) {
            view.performHapticFeedback(
                HapticFeedbackConstants.KEYBOARD_TAP,
                HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING
            )
        }
    }
}

@Composable
fun FlatPanel(
    modifier: Modifier = Modifier,
    background: Color = VelxidColors.Surface,
    borderColor: Color = VelxidColors.Border,
    padding: Dp = 12.dp,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(background)
            .border(1.dp, borderColor, shape)
            .padding(padding)
    ) {
        content()
    }
}

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            letterSpacing = 1.sp,
            color = VelxidColors.TextMuted
        ),
        modifier = modifier
    )
}

@Composable
fun <T> SegmentedSelector(
    items: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = VelxidColors.Emerald
) {
    val shape = RoundedCornerShape(5.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(VelxidColors.Background)
            .border(1.dp, VelxidColors.Border, shape)
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        items.forEach { item ->
            val isSelected = item == selected
            val itemShape = RoundedCornerShape(4.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(itemShape)
                    .background(if (isSelected) activeColor.copy(alpha = 0.2f) else Color.Transparent)
                    .border(
                        width = 1.dp,
                        color = if (isSelected) activeColor else Color.Transparent,
                        shape = itemShape
                    )
                    .clickable { onSelect(item) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelOf(item),
                    fontSize = 12.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSelected) VelxidColors.TextPrimary else VelxidColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun CompactInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    monospace: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    trailing: (@Composable () -> Unit)? = null
) {
    val shape = RoundedCornerShape(5.dp)
    Column(modifier = modifier) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = VelxidColors.TextMuted
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(shape)
                .background(VelxidColors.Card)
                .border(1.dp, VelxidColors.Border, shape)
                .padding(start = 10.dp, end = if (trailing != null) 4.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        fontSize = 13.sp,
                        fontFamily = if (monospace) FontFamily.Monospace else FontFamily.SansSerif,
                        color = VelxidColors.Watermark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = 13.sp,
                        fontFamily = if (monospace) FontFamily.Monospace else FontFamily.SansSerif,
                        color = VelxidColors.TextPrimary
                    ),
                    cursorBrush = SolidColor(VelxidColors.Emerald),
                    visualTransformation = visualTransformation,
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (trailing != null) {
                trailing()
            }
        }
    }
}

@Composable
fun ControlButtonFace(
    item: ControlItem,
    active: Boolean,
    selected: Boolean = false,
    dimmed: Boolean = false,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(6.dp)
    val baseAlpha = if (dimmed) 0.25f else item.alpha.coerceIn(0.2f, 1.0f)
    val bgColor = when {
        active && item.latch -> VelxidColors.AmberDim.copy(alpha = (baseAlpha + 0.2f).coerceAtMost(0.95f))
        active -> VelxidColors.EmeraldDim.copy(alpha = (baseAlpha + 0.2f).coerceAtMost(0.95f))
        else -> VelxidColors.Surface.copy(alpha = baseAlpha * 0.85f)
    }
    val borderColor = when {
        selected -> VelxidColors.Amber
        active && item.latch -> VelxidColors.Amber
        active -> VelxidColors.Emerald
        else -> VelxidColors.TextPrimary.copy(alpha = baseAlpha * 0.45f)
    }
    val textColor = when {
        active -> VelxidColors.TextPrimary
        else -> VelxidColors.TextPrimary.copy(alpha = (baseAlpha + 0.15f).coerceAtMost(1f))
    }

    Box(
        modifier = modifier
            .size(
                width = (item.widthDp * item.scale).dp,
                height = (item.heightDp * item.scale).dp
            )
            .clip(shape)
            .background(bgColor)
            .border(if (selected) 1.5.dp else 1.dp, borderColor, shape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = item.label,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            fontSize = (if (item.label.length >= 5) 10f else 12f).sp,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
    }
}

@Composable
fun JoystickFace(
    item: ControlItem,
    knobOffset: Offset,
    active: Boolean,
    selected: Boolean = false,
    dimmed: Boolean = false,
    modifier: Modifier = Modifier
) {
    val sizeDp = (item.widthDp * item.scale).dp
    val baseAlpha = if (dimmed) 0.25f else item.alpha.coerceIn(0.2f, 1.0f)
    val ringColor = when {
        selected -> VelxidColors.Amber
        active -> VelxidColors.Emerald
        else -> VelxidColors.TextPrimary.copy(alpha = baseAlpha * 0.45f)
    }
    val fillColor = VelxidColors.Surface.copy(alpha = baseAlpha * 0.6f)
    val knobColor = if (active) {
        VelxidColors.Emerald.copy(alpha = (baseAlpha + 0.15f).coerceAtMost(0.95f))
    } else {
        VelxidColors.Card.copy(alpha = (baseAlpha + 0.15f).coerceAtMost(0.9f))
    }

    Box(modifier = modifier.size(sizeDp)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerR = size.minDimension / 2f - 2f
            val knobR = outerR * 0.38f
            val maxTravel = outerR - knobR
            val clamped = Offset(
                x = (knobOffset.x * maxTravel).coerceIn(-maxTravel, maxTravel),
                y = (knobOffset.y * maxTravel).coerceIn(-maxTravel, maxTravel)
            )
            drawCircle(color = fillColor, radius = outerR, center = center)
            drawCircle(color = ringColor, radius = outerR, center = center, style = Stroke(width = if (selected) 3f else 2f))
            drawLine(
                color = ringColor.copy(alpha = 0.25f),
                start = Offset(center.x - outerR * 0.6f, center.y),
                end = Offset(center.x + outerR * 0.6f, center.y),
                strokeWidth = 1f
            )
            drawLine(
                color = ringColor.copy(alpha = 0.25f),
                start = Offset(center.x, center.y - outerR * 0.6f),
                end = Offset(center.x, center.y + outerR * 0.6f),
                strokeWidth = 1f
            )
            drawCircle(color = knobColor, radius = knobR, center = center + clamped)
            drawCircle(color = ringColor, radius = knobR, center = center + clamped, style = Stroke(width = 2f))
        }
        if (item.kind == ControlKind.JOYSTICK && !active) {
            Text(
                text = "WASD",
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                color = VelxidColors.TextMuted.copy(alpha = baseAlpha),
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}
