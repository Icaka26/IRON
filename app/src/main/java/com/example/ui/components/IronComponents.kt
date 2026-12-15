package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.IronGold
import com.example.ui.theme.IronGoldDeep
import com.example.ui.theme.IronGoldLight
import com.example.ui.theme.IronMonoFont
import com.example.ui.theme.IronWhite
import com.example.ui.theme.LocalIronColors
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import coil.request.ImageRequest

/**
 * Maps any exercise name to its crisp bundled anatomical demonstration illustration (offline fallback).
 */
@DrawableRes
fun exerciseDrawableFor(exerciseName: String): Int {
    val n = exerciseName.lowercase(Locale.US)
    return when {
        listOf("squat", "leg", "lunge", "calf", "rdl", "hip", "glute", "hamstring", "quad", "split squat", "deadlift").any { it in n } ->
            R.drawable.img_exercise_legs_1797278159837
        listOf("row", "pull", "lat", "chin", "back", "shrug", "face pull", "pulldown").any { it in n } ->
            R.drawable.img_exercise_pull_1797278159223
        listOf("curl", "shoulder", "overhead", "ohp", "lateral", "raise", "bicep", "delts", "arnold", "abs", "core", "plank").any { it in n } ->
            R.drawable.img_exercise_arms_core_1797278161690
        else ->
            R.drawable.img_exercise_push_1797278158224
    }
}

/**
 * Maps an exercise name to the open-source GitHub artwork slug in:
 * https://github.com/AlexMollard/Open-Exercise-Art (transparent PNGs under /png/<slug>.png).
 */
fun openExerciseArtUrl(exerciseName: String): String {
    val n = exerciseName.lowercase(Locale.US).trim()
    val slug = when {
        "incline" in n && "dumbbell" in n && ("bench" in n || "press" in n) -> "incline-dumbbell-bench-press"
        "incline" in n && ("bench" in n || "press" in n) -> "incline-barbell-bench-press"
        "decline" in n && ("bench" in n || "press" in n) -> "decline-barbell-bench-press"
        "dumbbell" in n && "bench" in n -> "dumbbell-bench-press"
        "bench" in n -> "barbell-bench-press"
        "front squat" in n -> "front-squat"
        "goblet" in n && "squat" in n -> "goblet-squat"
        "hack squat" in n -> "hack-squat"
        "bulgarian" in n || "split squat" in n -> "bulgarian-split-squat"
        "squat" in n -> "barbell-squat"
        "romanian" in n || "rdl" in n -> "romanian-deadlift"
        "sumo" in n && "deadlift" in n -> "sumo-deadlift"
        "deadlift" in n -> "barbell-deadlift"
        "pull-up" in n || "pullup" in n || "pull up" in n -> "pull-up"
        "chin-up" in n || "chinup" in n || "chin up" in n -> "chin-up"
        "pulldown" in n || "pull-down" in n -> "lat-pulldown"
        "seated" in n && "row" in n -> "seated-cable-row"
        "dumbbell" in n && "row" in n -> "dumbbell-row"
        "t-bar" in n && "row" in n -> "t-bar-row"
        "row" in n -> "barbell-row"
        "arnold" in n -> "arnold-press"
        "dumbbell" in n && ("shoulder" in n || "overhead" in n) -> "dumbbell-shoulder-press"
        "overhead" in n || "ohp" in n || "military" in n || "shoulder press" in n -> "overhead-press"
        "lateral" in n && "raise" in n -> "lateral-raise"
        "front raise" in n -> "front-raise"
        "face pull" in n -> "face-pull"
        "hammer" in n && "curl" in n -> "hammer-curl"
        "preacher" in n && "curl" in n -> "preacher-curl"
        "dumbbell" in n && "curl" in n -> "dumbbell-curl"
        "curl" in n && "leg" !in n && "hamstring" !in n -> "barbell-curl"
        "skull" in n -> "skull-crusher"
        "pushdown" in n || "push-down" in n -> "tricep-pushdown"
        "tricep" in n && "extension" in n -> "overhead-tricep-extension"
        "dip" in n -> "dips"
        "leg press" in n -> "leg-press"
        "leg extension" in n -> "leg-extension"
        "leg curl" in n || "hamstring curl" in n -> "leg-curl"
        "lunge" in n -> "lunges"
        "hip thrust" in n -> "hip-thrust"
        "calf" in n -> "standing-calf-raise"
        "cable" in n && "fly" in n -> "cable-fly"
        "fly" in n || "pec" in n -> "dumbbell-fly"
        "push-up" in n || "pushup" in n || "push up" in n -> "push-up"
        "shrug" in n -> "barbell-shrug"
        "plank" in n -> "plank"
        "crunch" in n || "ab" in n -> "crunch"
        else -> n.replace(Regex("[^a-z0-9]+"), "-").trim('-')
    }
    return "https://raw.githubusercontent.com/AlexMollard/Open-Exercise-Art/main/png/$slug.png"
}

/**
 * Renders exercise artwork directly from AlexMollard/Open-Exercise-Art on GitHub via Coil,
 * framed on a clean high-contrast monochrome plate with automatic fallback to bundled art.
 */
@Composable
fun ExerciseArtImage(
    exerciseName: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 8.dp
) {
    val colors = LocalIronColors.current
    val context = LocalContext.current
    val fallbackPainter = painterResource(id = exerciseDrawableFor(exerciseName))
    val artUrl = openExerciseArtUrl(exerciseName)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(0xFFF4F4F6))
            .border(1.dp, colors.border, RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(artUrl)
                .crossfade(true)
                .build(),
            contentDescription = contentDescription ?: "$exerciseName illustration",
            placeholder = fallbackPainter,
            error = fallbackPainter,
            fallback = fallbackPainter,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp)
        )
    }
}

fun exerciseTargetMusclesFor(exerciseName: String): String {
    val n = exerciseName.lowercase(Locale.US)
    return when {
        listOf("bench", "chest", "fly", "dip", "pushup", "push-up", "incline", "pec").any { it in n } ->
            "Chest • Front Delts • Triceps"
        listOf("squat", "leg press", "quad", "lunge", "extension").any { it in n } ->
            "Quads • Glutes • Core"
        listOf("deadlift", "rdl", "hamstring", "hip thrust", "glute").any { it in n } ->
            "Posterior Chain • Glutes • Hamstrings"
        listOf("row", "pull", "lat", "chin", "back").any { it in n } ->
            "Lats • Rhomboids • Rear Delts • Biceps"
        listOf("curl", "bicep").any { it in n } ->
            "Biceps • Brachialis • Forearms"
        listOf("tricep", "skull", "pushdown").any { it in n } ->
            "Triceps Long & Lateral Head"
        listOf("shoulder", "ohp", "lateral", "raise", "delt", "arnold").any { it in n } ->
            "Anterior & Lateral Delts • Triceps"
        else -> "Primary Compound Movers • Stabilizers"
    }
}

/**
 * Pure transparent vector IRON blacksmith Anvil + forging Hammer emblem.
 * Drawn directly on Canvas so there is NEVER a dark/black background box on loading or light screens.
 */
@Composable
fun IronAnvilEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    inverted: Boolean = false
) {
    val colors = LocalIronColors.current
    val fill = if (inverted) IronWhite else colors.primaryText

    Canvas(
        modifier = modifier
            .width(size * 1.48f)
            .height(size * 1.15f)
    ) {
        val w = this.size.width
        val h = this.size.height

        // 1. Forging Hammer hovering above the anvil face (matching the IRON banner emblem)
        rotate(degrees = -23f, pivot = Offset(w * 0.52f, h * 0.22f)) {
            // Hammer head
            drawRoundRect(
                color = fill,
                topLeft = Offset(w * 0.37f, h * 0.08f),
                size = Size(w * 0.145f, h * 0.27f),
                cornerRadius = CornerRadius(w * 0.025f, w * 0.025f)
            )
            // Hammer handle extending to upper right
            drawRoundRect(
                color = fill,
                topLeft = Offset(w * 0.49f, h * 0.165f),
                size = Size(w * 0.37f, h * 0.085f),
                cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
            )
        }

        // 2. Classic IRON Blacksmith Anvil silhouette (transparent negative space around it)
        val anvilPath = Path().apply {
            // Left horn tip
            moveTo(w * 0.04f, h * 0.455f)
            // Flat horn top step -> main anvil face
            lineTo(w * 0.28f, h * 0.455f)
            lineTo(w * 0.28f, h * 0.415f)
            lineTo(w * 0.95f, h * 0.415f)
            // Right heel drop & overhang
            lineTo(w * 0.95f, h * 0.495f)
            lineTo(w * 0.78f, h * 0.56f)
            // Concave right waist curving down into flared foot
            cubicTo(w * 0.67f, h * 0.61f, w * 0.68f, h * 0.77f, w * 0.79f, h * 0.875f)
            lineTo(w * 0.79f, h * 0.95f)
            // Right foot bottom -> inner arch cutout
            lineTo(w * 0.60f, h * 0.95f)
            cubicTo(w * 0.56f, h * 0.875f, w * 0.44f, h * 0.875f, w * 0.40f, h * 0.95f)
            // Left foot bottom
            lineTo(w * 0.21f, h * 0.95f)
            lineTo(w * 0.21f, h * 0.875f)
            // Concave left waist curving up to horn belly
            cubicTo(w * 0.34f, h * 0.77f, w * 0.35f, h * 0.61f, w * 0.26f, h * 0.575f)
            // Curved underside of left horn back to tip
            cubicTo(w * 0.15f, h * 0.555f, w * 0.08f, h * 0.51f, w * 0.04f, h * 0.455f)
            close()
        }
        drawPath(path = anvilPath, color = fill)
    }
}

/**
 * Metallic gold sculptural trophy artwork matching Screen 13 & Screen 18.
 */
@Composable
fun IronGoldTrophyArtwork(
    modifier: Modifier = Modifier,
    size: Dp = 104.dp,
    primaryMetal: Color = IronGold,
    highlightMetal: Color = IronGoldLight,
    deepMetal: Color = IronGoldDeep
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val metallicBrush = Brush.linearGradient(
            colors = listOf(highlightMetal, primaryMetal, deepMetal),
            start = Offset(w * 0.2f, 0f),
            end = Offset(w * 0.85f, h)
        )

        drawArc(
            color = primaryMetal,
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.14f, h * 0.18f),
            size = Size(w * 0.24f, h * 0.28f),
            style = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
        )
        drawArc(
            color = deepMetal,
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.62f, h * 0.18f),
            size = Size(w * 0.24f, h * 0.28f),
            style = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
        )

        val cup = Path().apply {
            moveTo(w * 0.26f, h * 0.12f)
            lineTo(w * 0.74f, h * 0.12f)
            cubicTo(w * 0.74f, h * 0.45f, w * 0.62f, h * 0.58f, w * 0.50f, h * 0.58f)
            cubicTo(w * 0.38f, h * 0.58f, w * 0.26f, h * 0.45f, w * 0.26f, h * 0.12f)
            close()
        }
        drawPath(cup, brush = metallicBrush)

        drawRect(
            brush = metallicBrush,
            topLeft = Offset(w * 0.44f, h * 0.56f),
            size = Size(w * 0.12f, h * 0.18f)
        )

        val base = Path().apply {
            moveTo(w * 0.30f, h * 0.74f)
            lineTo(w * 0.70f, h * 0.74f)
            lineTo(w * 0.76f, h * 0.88f)
            lineTo(w * 0.24f, h * 0.88f)
            close()
        }
        drawPath(base, brush = metallicBrush)

        val star = Path().apply {
            val cx = w * 0.50f
            val cy = h * 0.32f
            val outer = w * 0.10f
            val inner = w * 0.042f
            for (i in 0 until 10) {
                val angle = (-90.0 + i * 36.0) * PI / 180.0
                val r = if (i % 2 == 0) outer else inner
                val x = cx + (r * cos(angle)).toFloat()
                val y = cy + (r * sin(angle)).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        drawPath(star, color = IronWhite.copy(alpha = 0.85f))
    }
}

/**
 * Apple-inspired precision 60-tick circular rotary dial matching Screen 12 (Light & Dark aware).
 */
@Composable
fun IronRotaryTimerDial(
    remainingSeconds: Int,
    totalSeconds: Int,
    paused: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 250.dp
) {
    val colors = LocalIronColors.current
    val rawProgress = if (totalSeconds > 0) {
        (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "rotary_progress"
    )

    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val formatted = String.format(Locale.US, "%02d:%02d", mins, secs)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val outerRadius = this.size.minDimension / 2f - 8.dp.toPx()
            val tickCount = 60
            val activeTicks = (tickCount * animatedProgress).toInt()

            for (i in 0 until tickCount) {
                val angleDeg = -90f + (i * 360f / tickCount)
                val angleRad = angleDeg * PI / 180.0
                val isMajor = i % 5 == 0
                val tickLength = if (isMajor) 18.dp.toPx() else 10.dp.toPx()
                val innerR = outerRadius - tickLength
                val start = Offset(
                    x = center.x + (innerR * cos(angleRad)).toFloat(),
                    y = center.y + (innerR * sin(angleRad)).toFloat()
                )
                val end = Offset(
                    x = center.x + (outerRadius * cos(angleRad)).toFloat(),
                    y = center.y + (outerRadius * sin(angleRad)).toFloat()
                )
                val isActive = i < activeTicks
                drawLine(
                    color = when {
                        isActive && paused -> colors.secondaryText
                        isActive -> colors.primaryText
                        else -> colors.border
                    },
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) 3.dp.toPx() else 1.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            drawCircle(
                color = colors.border,
                radius = outerRadius - 26.dp.toPx(),
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = formatted,
                fontFamily = IronMonoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 46.sp,
                color = colors.primaryText,
                letterSpacing = (-1.5).sp,
                style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum")
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (paused) "PAUSED" else "REST INTERVAL",
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondaryText,
                letterSpacing = 1.6.sp
            )
        }
    }
}

@Composable
fun MacroProgressRing(
    consumedCalories: Int,
    targetCalories: Int,
    modifier: Modifier = Modifier,
    size: Dp = 112.dp
) {
    val colors = LocalIronColors.current
    val fraction = if (targetCalories > 0) {
        (consumedCalories.toFloat() / targetCalories.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val sweep by animateFloatAsState(
        targetValue = fraction * 360f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "macro_ring"
    )
    val remaining = (targetCalories - consumedCalories).coerceAtLeast(0)

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 9.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(
                color = colors.border,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = colors.primaryText,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = String.format(Locale.US, "%,d", consumedCalories),
                fontFamily = IronMonoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = colors.primaryText
            )
            Text(
                text = "$remaining left",
                style = MaterialTheme.typography.bodySmall,
                color = colors.secondaryText,
                fontSize = 11.sp
            )
        }
    }
}

/**
 * Sleek precision trend line graph used for BOTH Body Weight Trend AND Individual Lift Progression.
 */
@Composable
fun WeightTrendGraph(
    weightsKg: List<Pair<String, Double>>,
    modifier: Modifier = Modifier,
    unitSuffix: String = "kg",
    highlightPeakGold: Boolean = true
) {
    if (weightsKg.isEmpty()) return
    val colors = LocalIronColors.current
    val ordered = weightsKg.take(12).reversed()
    val minW = (ordered.minOf { it.second } - 2.0).coerceAtLeast(0.0)
    val maxW = ordered.maxOf { it.second } + 2.0
    val span = (maxW - minW).coerceAtLeast(1.0)
    val delta = if (ordered.size >= 2) ordered.last().second - ordered.first().second else 0.0

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
        ) {
            val padH = 16.dp.toPx()
            val padV = 14.dp.toPx()
            val chartW = size.width - padH * 2
            val chartH = size.height - padV * 2

            for (i in 0..2) {
                val y = padV + chartH * (i / 2f)
                drawLine(
                    color = colors.border,
                    start = Offset(padH, y),
                    end = Offset(size.width - padH, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val points = ordered.mapIndexed { idx, pair ->
                val x = if (ordered.size == 1) size.width / 2f
                else padH + chartW * (idx.toFloat() / (ordered.size - 1).toFloat())
                val normY = ((pair.second - minW) / span).toFloat().coerceIn(0f, 1f)
                val y = padV + chartH * (1f - normY)
                Offset(x, y)
            }

            if (points.size > 1) {
                val linePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 1 until points.size) {
                        lineTo(points[i].x, points[i].y)
                    }
                }
                drawPath(
                    path = linePath,
                    color = colors.primaryText,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            points.forEachIndexed { idx, pt ->
                val isLast = idx == points.lastIndex
                drawCircle(
                    color = if (isLast && highlightPeakGold) IronGold else colors.primaryText,
                    radius = if (isLast) 5.5.dp.toPx() else 3.8.dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = colors.surface,
                    radius = 2.dp.toPx(),
                    center = pt
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = ordered.first().first,
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondaryText
            )
            val sign = if (delta > 0) "+" else ""
            val deltaLabel = if (ordered.size >= 2) " ($sign${String.format(Locale.US, "%.1f", delta)} $unitSuffix)" else ""
            Text(
                text = "${String.format(Locale.US, "%.1f", ordered.last().second)} $unitSuffix$deltaLabel",
                fontFamily = IronMonoFont,
                fontSize = 11.sp,
                color = if (delta > 0 && highlightPeakGold) colors.goldDeep else colors.primaryText,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = ordered.last().first,
                style = MaterialTheme.typography.labelSmall,
                color = colors.secondaryText
            )
        }
    }
}

@Composable
fun IronCard(
    modifier: Modifier = Modifier,
    containerColor: Color = LocalIronColors.current.surface,
    borderColor: Color = LocalIronColors.current.border,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun IronPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "",
    enabled: Boolean = true,
    loading: Boolean = false
) {
    val colors = LocalIronColors.current
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.buttonBg,
            contentColor = colors.buttonFg,
            disabledContainerColor = colors.surfaceSubtle,
            disabledContentColor = colors.secondaryText
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = colors.buttonFg,
                strokeWidth = 2.dp
            )
        } else {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun IronSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "",
    enabled: Boolean = true
) {
    val colors = LocalIronColors.current
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, colors.border),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colors.surface,
            contentColor = colors.primaryText
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun IronSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalIronColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surfaceSubtle)
            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (selected) colors.buttonBg else Color.Transparent)
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) colors.buttonFg else colors.secondaryText,
                    textAlign = TextAlign.Center,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun IronStepProgressBar(
    step: Int,
    totalSteps: Int,
    modifier: Modifier = Modifier
) {
    val colors = LocalIronColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            for (i in 1..totalSteps) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(2.5.dp)
                        .clip(CircleShape)
                        .background(if (i <= step) colors.primaryText else colors.border)
                )
            }
        }
        Text(
            text = "$step/$totalSteps",
            fontFamily = IronMonoFont,
            fontSize = 11.sp,
            color = colors.secondaryText,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun IronBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = LocalIronColors.current.surfaceSubtle,
    contentColor: Color = LocalIronColors.current.primaryText,
    borderColor: Color = LocalIronColors.current.border
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun AthleteAvatarBadge(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    dark: Boolean = true
) {
    val colors = LocalIronColors.current
    val initials = name.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "IR" }

    val bg = if (dark) colors.buttonBg else colors.surfaceElevated
    val fg = if (dark) colors.buttonFg else colors.primaryText

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, colors.border, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            fontFamily = IronMonoFont,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.34f).sp,
            color = fg
        )
    }
}

/**
 * Editorial monochrome + metallic gold Body Mass Index (BMI) readout with 4-zone scale.
 */
@Composable
fun IronBmiMeter(
    weightKg: Double,
    heightCm: Double,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val colors = LocalIronColors.current
    val bmi = com.example.data.calculateBmi(weightKg, heightCm)
    val category = com.example.data.bmiCategory(bmi)
    val isHealthy = bmi in 18.5..24.9
    val isWarning = bmi < 18.5 || bmi >= 30.0
    val markerFraction = ((bmi - 14.0) / (36.0 - 14.0)).toFloat().coerceIn(0.03f, 0.97f)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceElevated,
        border = BorderStroke(1.dp, if (isHealthy) colors.goldBorder else colors.border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = if (compact) 10.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "BMI",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.secondaryText
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f", bmi),
                        fontFamily = IronMonoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 18.sp else 20.sp,
                        color = colors.primaryText
                    )
                }
                IronBadge(
                    text = category,
                    containerColor = when {
                        isHealthy -> colors.goldTint
                        isWarning -> colors.fatigueBg
                        else -> colors.surface
                    },
                    contentColor = when {
                        isHealthy -> colors.goldDeep
                        isWarning -> colors.fatigueAmber
                        else -> colors.primaryText
                    },
                    borderColor = when {
                        isHealthy -> colors.goldBorder
                        isWarning -> colors.fatigueBorder
                        else -> colors.border
                    }
                )
            }

            // 4-Zone editorial bar (<18.5 | 18.5-24.9 | 25-29.9 | 30+)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
            ) {
                val trackH = 6.dp.toPx()
                val yTop = (size.height - trackH) / 2f
                val gap = 3.dp.toPx()
                val segWeights = listOf(0.205f, 0.295f, 0.227f, 0.273f)
                val segColors = listOf(
                    colors.border,
                    IronGold,
                    colors.secondaryText.copy(alpha = 0.55f),
                    colors.fatigueAmber.copy(alpha = 0.75f)
                )
                var xCursor = 0f
                val totalGap = gap * (segWeights.size - 1)
                val usableW = (size.width - totalGap).coerceAtLeast(1f)
                segWeights.forEachIndexed { idx, wFrac ->
                    val segW = usableW * wFrac
                    drawRoundRect(
                        color = segColors[idx],
                        topLeft = Offset(xCursor, yTop),
                        size = Size(segW, trackH),
                        cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                    )
                    xCursor += segW + gap
                }
                val markerX = size.width * markerFraction
                drawCircle(
                    color = colors.surface,
                    radius = 6.dp.toPx(),
                    center = Offset(markerX, size.height / 2f)
                )
                drawCircle(
                    color = colors.primaryText,
                    radius = 4.2.dp.toPx(),
                    center = Offset(markerX, size.height / 2f)
                )
            }

            if (!compact) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("<18.5", fontFamily = IronMonoFont, fontSize = 10.sp, color = colors.subtleText)
                    Text("18.5–24.9", fontFamily = IronMonoFont, fontSize = 10.sp, color = colors.goldDeep)
                    Text("25–29.9", fontFamily = IronMonoFont, fontSize = 10.sp, color = colors.subtleText)
                    Text("30+", fontFamily = IronMonoFont, fontSize = 10.sp, color = colors.subtleText)
                }
            }
        }
    }
}
