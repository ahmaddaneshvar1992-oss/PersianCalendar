package ir.persiancalendar.app.ui.qibla

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import ir.persiancalendar.app.core.calendar.PersianText
import ir.persiancalendar.app.core.location.LocationHelper
import ir.persiancalendar.app.core.prayer.Cities
import ir.persiancalendar.app.core.prayer.PrayerTimesCalculator
import ir.persiancalendar.app.data.prefs.AppSettings
import ir.persiancalendar.app.ui.components.SectionCard
import ir.persiancalendar.app.ui.components.rememberGpsServiceEnabler
import ir.persiancalendar.app.ui.theme.persianGoldColor
import ir.persiancalendar.app.ui.theme.successEmeraldColor
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val KAABA_LAT = 21.4225
private const val KAABA_LNG = 39.8262
private val NeedleRed = Color(0xFFD64545)

private fun dirLabel(deg: Double): String = when (((deg + 22.5) % 360 / 45).toInt()) {
    0 -> "شمال"
    1 -> "شمال‌شرق"
    2 -> "شرق"
    3 -> "جنوب‌شرق"
    4 -> "جنوب"
    5 -> "جنوب‌غرب"
    6 -> "غرب"
    else -> "شمال‌غرب"
}

/**
 * قبله‌نما با چرخش پیوستهٔ بدون پرش از ۰/۳۶۰، نشانگر بالای صفحه و کارت‌های اطلاعاتی
 */
@Composable
fun QiblaScreen(settings: AppSettings) {
    val context = LocalContext.current

    var heading by remember { mutableStateOf<Float?>(null) }
    var continuousHeading by remember { mutableFloatStateOf(0f) }
    var sensorOk by remember { mutableStateOf(true) }
    var gps by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var gpsCity by remember { mutableStateOf("") }

    val sensorManager = remember {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }
    val rotationVector = remember { sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) }

    DisposableEffect(Unit) {
        if (rotationVector == null) {
            sensorOk = false
            onDispose { }
        } else {
            val rot = FloatArray(9)
            val ori = FloatArray(3)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    SensorManager.getRotationMatrixFromVector(rot, event.values)
                    SensorManager.getOrientation(rot, ori)
                    var deg = Math.toDegrees(ori[0].toDouble()).toFloat()
                    if (deg < 0f) deg += 360f
                    val prev = heading
                    if (prev == null) {
                        continuousHeading = deg
                    } else {
                        // کوتاه‌ترین مسیر زاویه‌ای برای جلوگیری از چرخش ناگهانی در ۰/۳۶۰
                        val delta = (((deg - prev + 540f) % 360f) - 180f)
                        continuousHeading += delta
                    }
                    heading = deg
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
            }
            sensorManager.registerListener(listener, rotationVector, SensorManager.SENSOR_DELAY_GAME)
            onDispose { sensorManager.unregisterListener(listener) }
        }
    }

    val animatedHeading by animateFloatAsState(
        targetValue = if (heading != null) -continuousHeading else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "qiblaDialAngle"
    )

    val city = Cities.list[settings.cityIndex.coerceIn(0, Cities.list.lastIndex)]
    val lat = gps?.first ?: city.lat
    val lng = gps?.second ?: city.lng
    val bearing = PrayerTimesCalculator.qiblaDirection(lat, lng)
    val distance = Cities.distanceKm(lat, lng, KAABA_LAT, KAABA_LNG)

    val aligned = heading?.let { hd ->
        abs(((bearing - hd + 540.0) % 360.0) - 180.0) <= 5.0
    } ?: false

    fun doFetchGps() {
        Toast.makeText(context, "در حال یافتن موقعیت…", Toast.LENGTH_SHORT).show()
        LocationHelper.fetchOnce(
            context,
            onResult = { la, lo ->
                gps = la to lo
                gpsCity = Cities.nearest(la, lo).second.name
                Toast.makeText(context, "موقعیت یافت شد: $gpsCity", Toast.LENGTH_SHORT).show()
            },
            onError = { msg -> Toast.makeText(context, msg, Toast.LENGTH_LONG).show() }
        )
    }

    val enableLocationService = rememberGpsServiceEnabler(
        onServiceReady = { doFetchGps() },
        onFailed = { msg -> Toast.makeText(context, msg, Toast.LENGTH_LONG).show() }
    )

    fun fetchGps() {
        if (LocationHelper.isServiceEnabled(context)) doFetchGps()
        else enableLocationService()
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) fetchGps()
        else Toast.makeText(context, "دسترسی به موقعیت داده نشد", Toast.LENGTH_SHORT).show()
    }

    fun locate() {
        val fine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (fine || coarse) fetchGps()
        else permLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    val emerald = successEmeraldColor()
    val gold = persianGoldColor()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        SectionCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 18.dp, horizontal = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val primary = MaterialTheme.colorScheme.primary
                val onPrimary = MaterialTheme.colorScheme.onPrimary
                val outlineColor = MaterialTheme.colorScheme.outline
                val surfaceFill = MaterialTheme.colorScheme.surfaceContainer

                Canvas(modifier = Modifier.size(252.dp)) {
                    drawCompass(
                        dialRotation = animatedHeading,
                        bearing = bearing.toFloat(),
                        primary = primary,
                        onPrimary = onPrimary,
                        outlineColor = outlineColor,
                        dialBg = surfaceFill,
                        emerald = emerald,
                        gold = gold,
                        aligned = aligned
                    )
                }

                Spacer(Modifier.height(10.dp))

                Text(
                    text = PersianText.toPersianDigits(bearing.roundToInt().toString()) + "°",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = if (aligned) emerald else MaterialTheme.colorScheme.primary
                )

                AnimatedVisibility(
                    visible = aligned,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        shape = CircleShape,
                        color = emerald.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, emerald.copy(alpha = 0.45f)),
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = emerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "رو به قبله",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = emerald
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (heading != null)
                        "گوشی را صاف نگه دارید و بچرخانید تا کعبه به نشانگر بالای صفحه برسد"
                    else
                        "از ${gps?.let { gpsCity } ?: city.name} به سمت ${dirLabel(bearing)} از شمال جغرافیایی",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = { locate() },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("qibla_gps_button")
            ) {
                Icon(
                    Icons.Filled.MyLocation,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("مکان‌یابی با GPS")
            }
            OutlinedButton(
                onClick = {
                    gps = null
                    gpsCity = ""
                    Toast.makeText(
                        context,
                        "محاسبه بر اساس شهر اوقات شرعی: ${city.name}",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("qibla_city_reset_button")
            ) {
                Icon(
                    Icons.Filled.LocationCity,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("شهر اوقات شرعی")
            }
        }

        Spacer(Modifier.height(10.dp))

        // شبکهٔ ۲×۲ اطلاعات قبله
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QiblaMetricTile(
                title = "جهت قبله",
                value = "${dirLabel(bearing)} (${PersianText.toPersianDigits(bearing.roundToInt().toString())}°)",
                modifier = Modifier.weight(1f)
            )
            QiblaMetricTile(
                title = "فاصله تا کعبه",
                value = PersianText.toPersianDigits(
                    String.format("%,d", distance.roundToInt()).replace(',', '٬')
                ) + " کیلومتر",
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QiblaMetricTile(
                title = "موقعیت مبنا",
                value = (if (gps != null) "GPS — " else "") + (gps?.let { gpsCity } ?: city.name),
                modifier = Modifier.weight(1f)
            )
            QiblaMetricTile(
                title = "حسگر قطب‌نما",
                value = if (sensorOk && heading != null) "فعال و دقیق"
                else if (!sensorOk) "ناموجود در دستگاه" else "در انتظار داده",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(10.dp))

        SectionCard {
            Text(
                "نکته: برای دقت بیشتر، گوشی را به‌صورت افقی نگه دارید و از میدان‌های مغناطیسی (آهن‌ربا یا قاب فلزی) دور کنید. در صورت نیاز گوشی را به شکل ۸ حرکت دهید تا حسگر کالیبره شود.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(14.dp)
            )
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun QiblaMetricTile(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(3.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private fun DrawScope.drawCompass(
    dialRotation: Float,
    bearing: Float,
    primary: Color,
    onPrimary: Color,
    outlineColor: Color,
    dialBg: Color,
    emerald: Color,
    gold: Color,
    aligned: Boolean
) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = size.width / 2f - 14.dp.toPx()

    // هالهٔ ملایم هم‌راستایی
    if (aligned) {
        drawCircle(
            color = emerald.copy(alpha = 0.14f),
            radius = r + 10.dp.toPx(),
            style = Fill
        )
    }

    // نشانگر ثابت در ۱۲ ساعت برای هم‌ترازی با کعبه
    val pointer = Path().apply {
        moveTo(cx, cy - r - 2.dp.toPx())
        lineTo(cx - 7.dp.toPx(), cy - r - 12.dp.toPx())
        lineTo(cx + 7.dp.toPx(), cy - r - 12.dp.toPx())
        close()
    }
    drawPath(pointer, color = if (aligned) emerald else gold, style = Fill)

    drawCircle(color = dialBg, radius = r, style = Fill)
    drawCircle(
        color = if (aligned) emerald else outlineColor.copy(alpha = 0.65f),
        radius = r,
        style = Stroke(width = if (aligned) 2.5.dp.toPx() else 1.8.dp.toPx())
    )
    drawCircle(
        color = outlineColor.copy(alpha = 0.28f),
        radius = r * 0.78f,
        style = Stroke(width = 1.dp.toPx())
    )

    // ۷۲ تیک ۵ درجه‌ای
    for (i in 0 until 72) {
        val deg = i * 5
        val a = Math.toRadians(deg.toDouble())
        val isMajor = deg % 90 == 0
        val isMed = deg % 15 == 0
        val len = when {
            isMajor -> 12.dp.toPx()
            isMed -> 7.dp.toPx()
            else -> 3.5.dp.toPx()
        }
        drawLine(
            color = if (isMajor) primary.copy(alpha = 0.8f) else outlineColor.copy(alpha = 0.55f),
            start = Offset((cx + (r - 2f) * sin(a)).toFloat(), (cy - (r - 2f) * cos(a)).toFloat()),
            end = Offset((cx + (r - 2f - len) * sin(a)).toFloat(), (cy - (r - 2f - len) * cos(a)).toFloat()),
            strokeWidth = if (isMajor) 2.2.dp.toPx() else if (isMed) 1.5.dp.toPx() else 0.9.dp.toPx()
        )
    }

    rotate(degrees = dialRotation, pivot = Offset(cx, cy)) {
        val nc = drawContext.canvas.nativeCanvas
        val redPaint = android.graphics.Paint().apply {
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
            isFakeBoldText = true
            textSize = 13.sp.toPx()
            color = android.graphics.Color.parseColor("#D64545")
        }
        val grayPaint = android.graphics.Paint().apply {
            textAlign = android.graphics.Paint.Align.CENTER
            isAntiAlias = true
            textSize = 11.5.sp.toPx()
            color = android.graphics.Color.parseColor("#758278")
        }

        nc.drawText("شمال", cx, cy - r + 26.dp.toPx(), redPaint)
        nc.drawText("شرق", cx + r - 24.dp.toPx(), cy + 4.dp.toPx(), grayPaint)
        nc.drawText("جنوب", cx, cy + r - 18.dp.toPx(), grayPaint)
        nc.drawText("غرب", cx - r + 24.dp.toPx(), cy + 4.dp.toPx(), grayPaint)

        rotate(degrees = bearing, pivot = Offset(cx, cy)) {
            val tipY = cy - r * 0.63f
            val needle = Path().apply {
                moveTo(cx, tipY)
                lineTo(cx - 8.dp.toPx(), cy)
                lineTo(cx + 8.dp.toPx(), cy)
                close()
            }
            drawPath(needle, if (aligned) emerald else NeedleRed, style = Fill)
            drawKaaba(cx = cx, tipY = tipY, w = 24.dp.toPx())
        }
    }

    drawCircle(color = if (aligned) emerald else primary, radius = 8.5.dp.toPx(), style = Fill)
    drawCircle(color = onPrimary, radius = 3.dp.toPx(), style = Fill)
}

private fun DrawScope.drawKaaba(cx: Float, tipY: Float, w: Float) {
    val h = w * 0.78f
    val left = cx - w / 2f
    val top = tipY - h
    drawRoundRect(
        color = Color(0xFF1B1410),
        topLeft = Offset(left, top),
        size = Size(w, h),
        cornerRadius = CornerRadius(3f, 3f)
    )
    drawRect(
        color = Color(0xFFC9A227),
        topLeft = Offset(left, top + h * 0.38f),
        size = Size(w, h * 0.2f)
    )
    drawRect(
        color = Color(0xFFC9A227),
        topLeft = Offset(cx - w * 0.14f, tipY - h * 0.3f),
        size = Size(w * 0.28f, h * 0.3f)
    )
    drawRoundRect(
        color = Color(0xFFC9A227),
        topLeft = Offset(left, top),
        size = Size(w, h),
        cornerRadius = CornerRadius(3f, 3f),
        style = Stroke(width = 1.6f)
    )
}
