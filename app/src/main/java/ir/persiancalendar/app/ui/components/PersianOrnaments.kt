package ir.persiancalendar.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ir.persiancalendar.app.ui.theme.persianGoldColor
import kotlin.math.cos
import kotlin.math.sin

/**
 * ستارهٔ هشت‌پر ایرانی (شمسه / ربع الحزب) — کشیده‌شده با Canvas برای تزئین سربرگ و نشان‌ها
 */
@Composable
fun ShamsehStarIcon(
    modifier: Modifier = Modifier,
    color: Color = persianGoldColor(),
    size: Dp = 26.dp,
    strokeWidth: Dp = 1.6.dp,
    filledCenter: Boolean = false
) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val side = this.size.minDimension * 0.62f
        val half = side / 2f
        val stroke = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round)

        rotate(degrees = 0f, pivot = Offset(cx, cy)) {
            drawRect(
                color = color,
                topLeft = Offset(cx - half, cy - half),
                size = Size(side, side),
                style = stroke
            )
        }
        rotate(degrees = 45f, pivot = Offset(cx, cy)) {
            drawRect(
                color = color,
                topLeft = Offset(cx - half, cy - half),
                size = Size(side, side),
                style = stroke
            )
        }
        if (filledCenter) {
            drawCircle(
                color = color.copy(alpha = 0.85f),
                radius = this.size.minDimension * 0.12f,
                center = Offset(cx, cy)
            )
        } else {
            drawCircle(
                color = color.copy(alpha = 0.7f),
                radius = this.size.minDimension * 0.11f,
                center = Offset(cx, cy),
                style = Stroke(width = (strokeWidth * 0.75f).toPx())
            )
        }
    }
}

/**
 * نقش هندسی اسلیمی/شمسه کم‌رنگ در گوشه‌های پس‌زمینهٔ کارت‌های اصلی
 */
fun DrawScope.drawShamsehLatticeWatermark(
    color: Color,
    centerOffset: Offset = Offset(size.width * 0.1f, size.height * 0.25f),
    radius: Float = size.minDimension * 0.55f
) {
    val rings = 3
    for (r in 1..rings) {
        val curR = radius * (r / rings.toFloat())
        drawCircle(
            color = color.copy(alpha = 0.09f - r * 0.02f),
            radius = curR,
            center = centerOffset,
            style = Stroke(width = 1.1.dp.toPx())
        )
    }
    val petals = 8
    val stroke = Stroke(width = 1.dp.toPx())
    val squareSide = radius * 0.72f
    rotate(degrees = 0f, pivot = centerOffset) {
        drawRect(
            color = color.copy(alpha = 0.07f),
            topLeft = Offset(centerOffset.x - squareSide / 2f, centerOffset.y - squareSide / 2f),
            size = Size(squareSide, squareSide),
            style = stroke
        )
    }
    rotate(degrees = 45f, pivot = centerOffset) {
        drawRect(
            color = color.copy(alpha = 0.07f),
            topLeft = Offset(centerOffset.x - squareSide / 2f, centerOffset.y - squareSide / 2f),
            size = Size(squareSide, squareSide),
            style = stroke
        )
    }
    for (i in 0 until petals) {
        val angle = (i * 45.0) * (Math.PI / 180.0)
        val end = Offset(
            x = centerOffset.x + (radius * cos(angle)).toFloat(),
            y = centerOffset.y + (radius * sin(angle)).toFloat()
        )
        drawLine(
            color = color.copy(alpha = 0.06f),
            start = centerOffset,
            end = end,
            strokeWidth = 0.9.dp.toPx()
        )
    }
}

/**
 * جداکنندهٔ طلایی با ستارهٔ کوچک در دو طرف متن تاریخ — مطابق تصویر مرجع ۱
 */
@Composable
fun GoldOrnamentDividerLabel(
    text: String,
    modifier: Modifier = Modifier,
    goldColor: Color = persianGoldColor(),
    textColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, goldColor.copy(alpha = 0.55f))
                    )
                )
        )
        Spacer(Modifier.width(6.dp))
        DiamondPip(color = goldColor, pipSize = 7.dp)
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            color = textColor
        )
        Spacer(Modifier.width(8.dp))
        DiamondPip(color = goldColor, pipSize = 7.dp)
        Spacer(Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(goldColor.copy(alpha = 0.55f), Color.Transparent)
                    )
                )
        )
    }
}

@Composable
private fun DiamondPip(color: Color, pipSize: Dp) {
    Canvas(modifier = Modifier.size(pipSize)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val path = Path().apply {
            moveTo(cx, 0f)
            lineTo(w, cy)
            lineTo(cx, h)
            lineTo(0f, cy)
            close()
        }
        drawPath(path = path, color = color)
    }
}

/**
 * سیلوئت طلایی گنبد و گلدسته مسجد — برای کارت و پیش‌نمایش ویجت اوقات شرعی (مطابق تصویر مرجع ۳)
 */
@Composable
fun MosqueSilhouetteCanvas(
    modifier: Modifier = Modifier,
    goldColor: Color = persianGoldColor()
) {
    Canvas(modifier = modifier) {
        val w = this.size.width
        val h = this.size.height
        val brush = Brush.verticalGradient(
            colors = listOf(
                goldColor.copy(alpha = 0.95f),
                goldColor.copy(alpha = 0.50f)
            )
        )

        // پایه افقی
        drawRect(
            brush = brush,
            topLeft = Offset(w * 0.08f, h * 0.84f),
            size = Size(w * 0.84f, h * 0.16f)
        )

        // مناره چپ
        drawRect(
            brush = brush,
            topLeft = Offset(w * 0.14f, h * 0.30f),
            size = Size(w * 0.09f, h * 0.55f)
        )
        val leftMinaretCap = Path().apply {
            moveTo(w * 0.14f, h * 0.30f)
            lineTo(w * 0.185f, h * 0.14f)
            lineTo(w * 0.23f, h * 0.30f)
            close()
        }
        drawPath(leftMinaretCap, brush = brush)

        // مناره راست
        drawRect(
            brush = brush,
            topLeft = Offset(w * 0.77f, h * 0.36f),
            size = Size(w * 0.08f, h * 0.49f)
        )
        val rightMinaretCap = Path().apply {
            moveTo(w * 0.77f, h * 0.36f)
            lineTo(w * 0.81f, h * 0.22f)
            lineTo(w * 0.85f, h * 0.36f)
            close()
        }
        drawPath(rightMinaretCap, brush = brush)

        // گنبد اصلی
        val dome = Path().apply {
            moveTo(w * 0.30f, h * 0.84f)
            lineTo(w * 0.30f, h * 0.60f)
            cubicTo(
                w * 0.30f, h * 0.34f,
                w * 0.48f, h * 0.26f,
                w * 0.50f, h * 0.18f
            )
            cubicTo(
                w * 0.52f, h * 0.26f,
                w * 0.70f, h * 0.34f,
                w * 0.70f, h * 0.60f
            )
            lineTo(w * 0.70f, h * 0.84f)
            close()
        }
        drawPath(dome, brush = brush)

        // هلال / نوک گنبد
        drawLine(
            color = goldColor,
            start = Offset(w * 0.50f, h * 0.18f),
            end = Offset(w * 0.50f, h * 0.08f),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}
