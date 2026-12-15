package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalIronColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * IRON — Custom 1:1 Brand UI Icon System matching the IRON Logo & Icon System sheet.
 * Clean uniform geometric stroke (~1.75dp on 24x24 grid) across Navigation, Training,
 * Health/Metrics, Diet/Allergies, and System/Utility. Zero Google/iOS stock emojis.
 */
enum class IronIconType {
    // 01 / Navigation & Core
    HOME,
    TRAIN,
    FUEL,
    ARENA,
    SETTINGS,
    PROFILE,
    BELL,
    DM,
    SEARCH,

    // 02 / Workout & Training
    DUMBBELL,
    REST_TIMER,
    TIMER,
    AI_SPARK,
    ACTIVE_LOG,
    TROPHY,
    PLAY,
    PAUSE,
    LIVE_WORKOUT,
    SKIP,
    CROWN,
    TREND_UP,
    STAR_PR,

    // 03 / Health & Metrics
    STREAK_FLAME,
    BODY_SCALE,
    HEIGHT_RULER,
    STEPS,
    HEART_RATE,
    WATCH,
    SLEEP,
    WATER_DROP,
    SNOWFLAKE,
    HOLIDAY,

    // 04 / Diet, Drinks & Supplements
    ENERGY_CAN,
    MILK_BOTTLE,
    COFFEE_CUP,
    SHAKER_CUP,
    APPLE,
    CAPSULE,
    SWAP,

    // 05 / Social, System & Utility
    HEART,
    HEART_FILLED,
    COMMENT,
    SHARE,
    COPY,
    VIDEO_REEL,
    CAMERA,
    LOCK,
    PLUS,
    MINUS,
    CHECK,
    CLOSE,
    BACK,
    ARROW_RIGHT,
    SEND,
    GROUP,
    SUN,
    MOON,
    EMAIL,
    PHONE,
    CALENDAR,
    EDIT,
    SHIELD,
    LOGOUT,
    WARNING,
    TRASH,
    CHEVRON_UP,
    CHEVRON_DOWN,
    BARBELL,
    HEALTH_SYNC,
    NUT_FREE,
    DAIRY_FREE,
    GLUTEN_FREE,
    DAILY_PROGRESS,
    GENDER,
    INFO,
    EYE,
    EYE_OFF
}

@DrawableRes
private fun sheetDrawableFor(type: IronIconType): Int? = when (type) {
    // 01 / Navigation & Core
    IronIconType.HOME -> R.drawable.ic_sheet_home
    IronIconType.TRAIN -> R.drawable.ic_sheet_workouts
    IronIconType.BARBELL -> R.drawable.ic_sheet_barbell
    IronIconType.ARENA, IronIconType.GROUP -> R.drawable.ic_sheet_community
    IronIconType.TROPHY -> R.drawable.ic_sheet_leaderboard
    IronIconType.PROFILE -> R.drawable.ic_sheet_profile
    IronIconType.BELL -> R.drawable.ic_sheet_notifications
    IronIconType.DM, IronIconType.COMMENT -> R.drawable.ic_sheet_chat
    IronIconType.SEARCH -> R.drawable.ic_sheet_search
    IronIconType.SETTINGS -> R.drawable.ic_sheet_settings

    // 02 / Workout & Training
    IronIconType.DUMBBELL -> R.drawable.ic_sheet_dumbbell
    IronIconType.REST_TIMER -> R.drawable.ic_sheet_rest_timer
    IronIconType.TIMER -> R.drawable.ic_sheet_stopwatch
    IronIconType.AI_SPARK -> R.drawable.ic_sheet_ai_generator
    IronIconType.ACTIVE_LOG -> R.drawable.ic_sheet_active_log
    IronIconType.STAR_PR -> R.drawable.ic_sheet_pr_milestone
    IronIconType.PLAY -> R.drawable.ic_sheet_play
    IronIconType.PAUSE -> R.drawable.ic_sheet_pause
    IronIconType.LIVE_WORKOUT -> R.drawable.ic_sheet_live_workout

    // 03 / Health & Metrics
    IronIconType.STREAK_FLAME -> R.drawable.ic_sheet_calories_flame
    IronIconType.BODY_SCALE -> R.drawable.ic_sheet_weight_scale
    IronIconType.HEIGHT_RULER -> R.drawable.ic_sheet_height_ruler
    IronIconType.STEPS -> R.drawable.ic_sheet_steps
    IronIconType.HEART_RATE -> R.drawable.ic_sheet_heart_rate
    IronIconType.WATCH -> R.drawable.ic_sheet_smartwatch
    IronIconType.SLEEP, IronIconType.MOON -> R.drawable.ic_sheet_sleep
    IronIconType.WATER_DROP -> R.drawable.ic_sheet_water_drop
    IronIconType.HEALTH_SYNC -> R.drawable.ic_sheet_health_sync

    // 04 / Diet & Allergies
    IronIconType.FUEL -> R.drawable.ic_sheet_meal_plan
    IronIconType.NUT_FREE -> R.drawable.ic_sheet_nut_free
    IronIconType.DAIRY_FREE -> R.drawable.ic_sheet_dairy_free
    IronIconType.GLUTEN_FREE -> R.drawable.ic_sheet_gluten_free
    IronIconType.SWAP -> R.drawable.ic_sheet_swap_meal
    IronIconType.COFFEE_CUP -> R.drawable.ic_sheet_coffee
    IronIconType.APPLE -> R.drawable.ic_sheet_apple
    IronIconType.SHAKER_CUP -> R.drawable.ic_sheet_protein_shaker
    IronIconType.DAILY_PROGRESS -> R.drawable.ic_sheet_daily_progress

    // 05 / System & Utility
    IronIconType.LOCK -> R.drawable.ic_sheet_lock
    IronIconType.EMAIL -> R.drawable.ic_sheet_email
    IronIconType.PHONE -> R.drawable.ic_sheet_phone
    IronIconType.CALENDAR -> R.drawable.ic_sheet_calendar
    IronIconType.GENDER -> R.drawable.ic_sheet_gender
    IronIconType.EDIT -> R.drawable.ic_sheet_edit
    IronIconType.CHECK -> R.drawable.ic_sheet_checkmark
    IronIconType.INFO -> R.drawable.ic_sheet_info
    IronIconType.SHIELD -> R.drawable.ic_sheet_privacy
    else -> null
}

@Composable
fun IronIcon(
    type: IronIconType,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    tint: Color = LocalIronColors.current.primaryText,
    filled: Boolean = false
) {
    val sheetRes = sheetDrawableFor(type)
    if (sheetRes != null) {
        Image(
            painter = painterResource(id = sheetRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            colorFilter = ColorFilter.tint(tint),
            modifier = modifier.size(size)
        )
        return
    }

    Canvas(
        modifier = modifier
            .size(size) // Strict 1:1 aspect ratio
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else Modifier
            )
    ) {
        val u = this.size.minDimension / 24f
        val stroke = Stroke(
            width = (1.75f * u).coerceAtLeast(1.25.dp.toPx()),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        val thinStroke = Stroke(
            width = (1.45f * u).coerceAtLeast(1.05.dp.toPx()),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        when (type) {
            // 01 / NAVIGATION & CORE
            IronIconType.HOME -> {
                // Sheet: crisp pitched roof house with centered bottom doorway
                val house = Path().apply {
                    moveTo(3.2f * u, 11.2f * u)
                    lineTo(12f * u, 3.6f * u)
                    lineTo(20.8f * u, 11.2f * u)
                }
                drawPath(house, tint, style = stroke)
                val body = Path().apply {
                    moveTo(5.6f * u, 9.6f * u)
                    lineTo(5.6f * u, 19.8f * u)
                    lineTo(18.4f * u, 19.8f * u)
                    lineTo(18.4f * u, 9.6f * u)
                }
                drawPath(body, tint, style = stroke)
                val door = Path().apply {
                    moveTo(9.8f * u, 19.8f * u)
                    lineTo(9.8f * u, 14.2f * u)
                    lineTo(14.2f * u, 14.2f * u)
                    lineTo(14.2f * u, 19.8f * u)
                }
                drawPath(door, tint, style = stroke)
            }

            IronIconType.TRAIN -> {
                // Sheet: horizontal barbell with tall inner plates + medium outer plates + collar tips
                drawLine(tint, Offset(8.2f * u, 12f * u), Offset(15.8f * u, 12f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(2.2f * u, 12f * u), Offset(3.4f * u, 12f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(20.6f * u, 12f * u), Offset(21.8f * u, 12f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                // Inner tall plates
                drawRoundRect(tint, Offset(5.8f * u, 6.2f * u), Size(2.4f * u, 11.6f * u), CornerRadius(0.9f * u), style = stroke)
                drawRoundRect(tint, Offset(15.8f * u, 6.2f * u), Size(2.4f * u, 11.6f * u), CornerRadius(0.9f * u), style = stroke)
                // Outer shorter plates
                drawRoundRect(tint, Offset(3.4f * u, 8.2f * u), Size(2.4f * u, 7.6f * u), CornerRadius(0.8f * u), style = stroke)
                drawRoundRect(tint, Offset(18.2f * u, 8.2f * u), Size(2.4f * u, 7.6f * u), CornerRadius(0.8f * u), style = stroke)
            }

            IronIconType.DUMBBELL -> {
                // Sheet: 45-degree angled dumbbell
                rotate(-45f, pivot = Offset(12f * u, 12f * u)) {
                    drawLine(tint, Offset(8.4f * u, 12f * u), Offset(15.6f * u, 12f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                    drawRoundRect(tint, Offset(5.8f * u, 6.8f * u), Size(2.5f * u, 10.4f * u), CornerRadius(0.9f * u), style = stroke)
                    drawRoundRect(tint, Offset(15.7f * u, 6.8f * u), Size(2.5f * u, 10.4f * u), CornerRadius(0.9f * u), style = stroke)
                    drawRoundRect(tint, Offset(3.6f * u, 8.6f * u), Size(2.2f * u, 6.8f * u), CornerRadius(0.8f * u), style = stroke)
                    drawRoundRect(tint, Offset(18.2f * u, 8.6f * u), Size(2.2f * u, 6.8f * u), CornerRadius(0.8f * u), style = stroke)
                }
            }

            IronIconType.FUEL -> {
                // Sheet 04 MEAL PLAN: fork on left, leaf bowl in center, knife on right
                // Fork
                drawLine(tint, Offset(4.4f * u, 4.5f * u), Offset(4.4f * u, 19.5f * u), strokeWidth = thinStroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(3.1f * u, 4.5f * u), Offset(3.1f * u, 9.2f * u), strokeWidth = thinStroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(5.7f * u, 4.5f * u), Offset(5.7f * u, 9.2f * u), strokeWidth = thinStroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(3.1f * u, 9.2f * u), Offset(5.7f * u, 9.2f * u), strokeWidth = thinStroke.width, cap = StrokeCap.Round)
                // Center bowl
                val bowl = Path().apply {
                    moveTo(7.4f * u, 13.5f * u)
                    lineTo(16.6f * u, 13.5f * u)
                    cubicTo(16.6f * u, 17.8f * u, 14.5f * u, 19.6f * u, 12f * u, 19.6f * u)
                    cubicTo(9.5f * u, 19.6f * u, 7.4f * u, 17.8f * u, 7.4f * u, 13.5f * u)
                    close()
                }
                drawPath(bowl, tint, style = thinStroke)
                // Two small leaves rising from bowl
                val leafL = Path().apply {
                    moveTo(12f * u, 13.4f * u)
                    cubicTo(9.2f * u, 12.6f * u, 8.8f * u, 9.8f * u, 10.8f * u, 8.6f * u)
                    cubicTo(12.2f * u, 9.8f * u, 12.2f * u, 11.8f * u, 12f * u, 13.4f * u)
                }
                drawPath(leafL, tint, style = thinStroke)
                val leafR = Path().apply {
                    moveTo(12f * u, 13.4f * u)
                    cubicTo(14.8f * u, 12.6f * u, 15.2f * u, 9.8f * u, 13.2f * u, 8.6f * u)
                    cubicTo(11.8f * u, 9.8f * u, 11.8f * u, 11.8f * u, 12f * u, 13.4f * u)
                }
                drawPath(leafR, tint, style = thinStroke)
                // Knife
                val knife = Path().apply {
                    moveTo(19.6f * u, 19.5f * u)
                    lineTo(19.6f * u, 4.5f * u)
                    quadraticTo(21.4f * u, 6.2f * u, 21.2f * u, 12.2f * u)
                    lineTo(19.6f * u, 12.8f * u)
                }
                drawPath(knife, tint, style = thinStroke)
            }

            IronIconType.ARENA, IronIconType.GROUP -> {
                // Sheet 01 COMMUNITY / ARENA: two clean overlapping athlete silhouettes
                drawCircle(tint, radius = 3.1f * u, center = Offset(9.2f * u, 8.2f * u), style = stroke)
                val frontBody = Path().apply {
                    moveTo(3.4f * u, 19.2f * u)
                    cubicTo(3.4f * u, 15.4f * u, 6f * u, 13.8f * u, 9.2f * u, 13.8f * u)
                    cubicTo(12.4f * u, 13.8f * u, 15f * u, 15.4f * u, 15f * u, 19.2f * u)
                    close()
                }
                drawPath(frontBody, tint, style = stroke)
                drawCircle(tint, radius = 2.6f * u, center = Offset(15.8f * u, 9.2f * u), style = stroke)
                val backBody = Path().apply {
                    moveTo(15.2f * u, 14.3f * u)
                    cubicTo(18.2f * u, 14.4f * u, 20.6f * u, 15.8f * u, 20.6f * u, 19.2f * u)
                    lineTo(15.4f * u, 19.2f * u)
                }
                drawPath(backBody, tint, style = stroke)
            }

            IronIconType.TROPHY -> {
                // Sheet 01 LEADERBOARD & 02 PR MILESTONE: cup with handles, pedestal & star
                val cup = Path().apply {
                    moveTo(6.8f * u, 4.4f * u)
                    lineTo(17.2f * u, 4.4f * u)
                    lineTo(16.6f * u, 10.6f * u)
                    cubicTo(16.2f * u, 13.8f * u, 14.2f * u, 15.2f * u, 12f * u, 15.2f * u)
                    cubicTo(9.8f * u, 15.2f * u, 7.8f * u, 13.8f * u, 7.4f * u, 10.6f * u)
                    close()
                }
                if (filled) drawPath(cup, tint) else drawPath(cup, tint, style = stroke)
                drawArc(tint, 90f, 180f, false, Offset(3.4f * u, 5.6f * u), Size(3.6f * u, 5.2f * u), style = stroke)
                drawArc(tint, -90f, 180f, false, Offset(17f * u, 5.6f * u), Size(3.6f * u, 5.2f * u), style = stroke)
                drawLine(tint, Offset(12f * u, 15.2f * u), Offset(12f * u, 18.4f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(8f * u, 19.8f * u), Offset(16f * u, 19.8f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(9.2f * u, 18.4f * u), Offset(14.8f * u, 18.4f * u), strokeWidth = thinStroke.width, cap = StrokeCap.Round)
            }

            IronIconType.SETTINGS -> {
                // Sheet 01 SETTINGS: precision 8-tooth gear
                val cx = 12f * u
                val cy = 12f * u
                drawCircle(tint, radius = 3.1f * u, center = Offset(cx, cy), style = stroke)
                val gear = Path()
                val teeth = 8
                val outerR = 9.2f * u
                val innerR = 6.8f * u
                val steps = teeth * 4
                for (i in 0 until steps) {
                    val angle = (i * (360.0 / steps) - 90.0) * PI / 180.0
                    val r = if (i % 4 == 0 || i % 4 == 1) outerR else innerR
                    val x = cx + (r * cos(angle)).toFloat()
                    val y = cy + (r * sin(angle)).toFloat()
                    if (i == 0) gear.moveTo(x, y) else gear.lineTo(x, y)
                }
                gear.close()
                drawPath(gear, tint, style = stroke)
            }

            IronIconType.PROFILE -> {
                // Sheet 01 PROFILE: clean circle head + closed shoulder arch
                drawCircle(tint, radius = 3.7f * u, center = Offset(12f * u, 7.6f * u), style = stroke)
                val shoulders = Path().apply {
                    moveTo(4.6f * u, 19.6f * u)
                    cubicTo(4.6f * u, 15.2f * u, 7.8f * u, 13.4f * u, 12f * u, 13.4f * u)
                    cubicTo(16.2f * u, 13.4f * u, 19.4f * u, 15.2f * u, 19.4f * u, 19.6f * u)
                    close()
                }
                drawPath(shoulders, tint, style = stroke)
            }

            IronIconType.BELL -> {
                // Sheet 01 NOTIFICATIONS: bell with clapper + top-right dot
                val bell = Path().apply {
                    moveTo(6.6f * u, 16.4f * u)
                    lineTo(6.6f * u, 10.6f * u)
                    cubicTo(6.6f * u, 6.8f * u, 9f * u, 4.8f * u, 12f * u, 4.8f * u)
                    cubicTo(15f * u, 4.8f * u, 17.4f * u, 6.8f * u, 17.4f * u, 10.6f * u)
                    lineTo(17.4f * u, 16.4f * u)
                    lineTo(19.2f * u, 17.8f * u)
                    lineTo(4.8f * u, 17.8f * u)
                    close()
                }
                drawPath(bell, tint, style = stroke)
                drawArc(tint, 0f, 180f, false, Offset(10.2f * u, 18.2f * u), Size(3.6f * u, 2.4f * u), style = stroke)
                drawCircle(tint, radius = 1.9f * u, center = Offset(17.6f * u, 6.4f * u))
            }

            IronIconType.DM -> {
                // Sheet 01 CHAT / MESSAGES: two overlapping speech bubbles
                val backBubble = Path().apply {
                    moveTo(4.2f * u, 10.5f * u)
                    cubicTo(4.2f * u, 6.6f * u, 7.2f * u, 4.4f * u, 10.8f * u, 4.4f * u)
                    cubicTo(14.4f * u, 4.4f * u, 17.4f * u, 6.6f * u, 17.4f * u, 10.5f * u)
                    cubicTo(17.4f * u, 13.8f * u, 14.4f * u, 16f * u, 10.8f * u, 16f * u)
                    lineTo(8.2f * u, 16f * u)
                    lineTo(4.6f * u, 18.2f * u)
                    lineTo(5.6f * u, 14.8f * u)
                    cubicTo(4.6f * u, 13.6f * u, 4.2f * u, 12.1f * u, 4.2f * u, 10.5f * u)
                    close()
                }
                drawPath(backBubble, tint, style = stroke)
                val frontArc = Path().apply {
                    moveTo(17.6f * u, 9.6f * u)
                    cubicTo(19.6f * u, 10.4f * u, 20.6f * u, 12.1f * u, 20.6f * u, 14f * u)
                    cubicTo(20.6f * u, 15.2f * u, 20.1f * u, 16.3f * u, 19.3f * u, 17.2f * u)
                    lineTo(20.1f * u, 19.8f * u)
                    lineTo(17.2f * u, 18.4f * u)
                    cubicTo(15.6f * u, 19f * u, 13.4f * u, 18.7f * u, 12.2f * u, 17.4f * u)
                }
                drawPath(frontArc, tint, style = thinStroke)
            }

            IronIconType.SEARCH -> {
                drawCircle(tint, radius = 6.2f * u, center = Offset(10.6f * u, 10.6f * u), style = stroke)
                drawLine(tint, Offset(15.2f * u, 15.2f * u), Offset(20f * u, 20f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            // 02 / WORKOUT & TRAINING
            IronIconType.REST_TIMER -> {
                // Sheet 02 REST TIMER: counterclockwise circular arrow around clock hands
                drawArc(tint, -90f, 270f, false, Offset(4.8f * u, 4.8f * u), Size(14.4f * u, 14.4f * u), style = stroke)
                drawLine(tint, Offset(4.8f * u, 12f * u), Offset(2.6f * u, 14.2f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(4.8f * u, 12f * u), Offset(7.2f * u, 14.2f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(12f * u, 8.2f * u), Offset(12f * u, 12.2f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(12f * u, 12.2f * u), Offset(15.2f * u, 13.8f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            IronIconType.TIMER -> {
                // Sheet 02 STOPWATCH: crown bar, side button, crisp circle + vertical hand
                drawCircle(tint, radius = 7.4f * u, center = Offset(12f * u, 13.2f * u), style = stroke)
                drawLine(tint, Offset(9.5f * u, 3.2f * u), Offset(14.5f * u, 3.2f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(12f * u, 3.2f * u), Offset(12f * u, 5.8f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(17.4f * u, 7.6f * u), Offset(19f * u, 6f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(12f * u, 13.2f * u), Offset(12f * u, 8.8f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawCircle(tint, radius = 1.1f * u, center = Offset(12f * u, 13.2f * u))
            }

            IronIconType.LIVE_WORKOUT -> {
                // Sheet 02 LIVE WORKOUT: stopwatch flanked by (( )) broadcast arcs
                drawCircle(tint, radius = 4.6f * u, center = Offset(12f * u, 12.8f * u), style = thinStroke)
                drawLine(tint, Offset(10.4f * u, 6.4f * u), Offset(13.6f * u, 6.4f * u), strokeWidth = thinStroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(12f * u, 12.8f * u), Offset(13.6f * u, 11.2f * u), strokeWidth = thinStroke.width, cap = StrokeCap.Round)
                // Left arcs
                drawArc(tint, 135f, 90f, false, Offset(4.4f * u, 7.4f * u), Size(6f * u, 10.6f * u), style = thinStroke)
                drawArc(tint, 140f, 80f, false, Offset(1.8f * u, 5.2f * u), Size(7f * u, 15f * u), style = thinStroke)
                // Right arcs
                drawArc(tint, -45f, 90f, false, Offset(13.6f * u, 7.4f * u), Size(6f * u, 10.6f * u), style = thinStroke)
                drawArc(tint, -40f, 80f, false, Offset(15.2f * u, 5.2f * u), Size(7f * u, 15f * u), style = thinStroke)
            }

            IronIconType.AI_SPARK -> {
                // Sheet 02 AI GENERATOR: 4-point spark star + crossing adaptive flow arrows
                val spark = Path().apply {
                    moveTo(7.4f * u, 3.6f * u)
                    quadraticTo(7.8f * u, 7.2f * u, 11.2f * u, 7.6f * u)
                    quadraticTo(7.8f * u, 8f * u, 7.4f * u, 11.6f * u)
                    quadraticTo(7f * u, 8f * u, 3.6f * u, 7.6f * u)
                    quadraticTo(7f * u, 7.2f * u, 7.4f * u, 3.6f * u)
                    close()
                }
                if (filled) drawPath(spark, tint) else drawPath(spark, tint, style = thinStroke)
                val flowUp = Path().apply {
                    moveTo(4.2f * u, 17.5f * u)
                    lineTo(9.4f * u, 17.5f * u)
                    lineTo(14.8f * u, 7.5f * u)
                    lineTo(19.6f * u, 7.5f * u)
                }
                drawPath(flowUp, tint, style = stroke)
                drawLine(tint, Offset(17.2f * u, 5.2f * u), Offset(19.8f * u, 7.5f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(17.2f * u, 9.8f * u), Offset(19.8f * u, 7.5f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                val flowDown = Path().apply {
                    moveTo(13.4f * u, 14.5f * u)
                    lineTo(15.4f * u, 17.5f * u)
                    lineTo(19.6f * u, 17.5f * u)
                }
                drawPath(flowDown, tint, style = stroke)
                drawLine(tint, Offset(17.2f * u, 15.2f * u), Offset(19.8f * u, 17.5f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(17.2f * u, 19.8f * u), Offset(19.8f * u, 17.5f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            IronIconType.ACTIVE_LOG -> {
                // Sheet 02 ACTIVE LOG: clipboard with checkmark
                drawRoundRect(tint, Offset(5.2f * u, 5.2f * u), Size(13.6f * u, 15.6f * u), CornerRadius(2.2f * u), style = stroke)
                drawRoundRect(tint, Offset(8.8f * u, 3.4f * u), Size(6.4f * u, 3.2f * u), CornerRadius(1.2f * u), style = stroke)
                val chk = Path().apply {
                    moveTo(8.8f * u, 13.4f * u)
                    lineTo(11.1f * u, 15.6f * u)
                    lineTo(15.4f * u, 10.8f * u)
                }
                drawPath(chk, tint, style = stroke)
            }

            IronIconType.PLAY -> {
                // Sheet 02 PLAY / START: circle enclosing crisp play triangle
                drawCircle(tint, radius = 8.4f * u, center = Offset(12f * u, 12f * u), style = stroke)
                val tri = Path().apply {
                    moveTo(10f * u, 8.6f * u)
                    lineTo(15.8f * u, 12f * u)
                    lineTo(10f * u, 15.4f * u)
                    close()
                }
                if (filled) drawPath(tri, tint) else drawPath(tri, tint, style = stroke)
            }

            IronIconType.PAUSE -> {
                // Sheet 02 PAUSE: two clean rounded vertical capsules
                drawRoundRect(tint, Offset(6.8f * u, 5.2f * u), Size(3.6f * u, 13.6f * u), CornerRadius(1.2f * u), style = if (filled) androidx.compose.ui.graphics.drawscope.Fill else stroke)
                drawRoundRect(tint, Offset(13.6f * u, 5.2f * u), Size(3.6f * u, 13.6f * u), CornerRadius(1.2f * u), style = if (filled) androidx.compose.ui.graphics.drawscope.Fill else stroke)
            }

            IronIconType.SKIP -> {
                val tri = Path().apply {
                    moveTo(5.5f * u, 5.8f * u)
                    lineTo(14.8f * u, 12f * u)
                    lineTo(5.5f * u, 18.2f * u)
                    close()
                }
                drawPath(tri, tint, style = stroke)
                drawLine(tint, Offset(18f * u, 5.8f * u), Offset(18f * u, 18.2f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            IronIconType.CROWN -> {
                val crown = Path().apply {
                    moveTo(3.5f * u, 17.5f * u)
                    lineTo(4.8f * u, 7.5f * u)
                    lineTo(9.2f * u, 12f * u)
                    lineTo(12f * u, 5.8f * u)
                    lineTo(14.8f * u, 12f * u)
                    lineTo(19.2f * u, 7.5f * u)
                    lineTo(20.5f * u, 17.5f * u)
                    close()
                }
                if (filled) drawPath(crown, tint) else drawPath(crown, tint, style = stroke)
                drawLine(tint, Offset(4f * u, 20f * u), Offset(20f * u, 20f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            IronIconType.TREND_UP -> {
                val trend = Path().apply {
                    moveTo(3.5f * u, 17.5f * u)
                    lineTo(9.2f * u, 11.8f * u)
                    lineTo(13.2f * u, 15.2f * u)
                    lineTo(20.2f * u, 7.2f * u)
                }
                drawPath(trend, tint, style = stroke)
                drawLine(tint, Offset(15.2f * u, 7.2f * u), Offset(20.2f * u, 7.2f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(20.2f * u, 7.2f * u), Offset(20.2f * u, 12.2f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            IronIconType.STAR_PR -> {
                val star = Path().apply {
                    val cx = 12f * u
                    val cy = 12f * u
                    val outer = 8.4f * u
                    val inner = 3.7f * u
                    for (i in 0 until 10) {
                        val angle = (-90.0 + i * 36.0) * PI / 180.0
                        val r = if (i % 2 == 0) outer else inner
                        val x = cx + (r * cos(angle)).toFloat()
                        val y = cy + (r * sin(angle)).toFloat()
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                    close()
                }
                if (filled) drawPath(star, tint) else drawPath(star, tint, style = stroke)
            }

            // 03 / HEALTH & METRICS
            IronIconType.STREAK_FLAME -> {
                // Sheet 03 ACTIVE / CALORIES: dual-tongue sculpted forge flame
                val outerFlame = Path().apply {
                    moveTo(12.6f * u, 3f * u)
                    cubicTo(16.6f * u, 6.8f * u, 18.8f * u, 10.6f * u, 18.6f * u, 14.4f * u)
                    cubicTo(18.4f * u, 18.4f * u, 15.6f * u, 20.8f * u, 12f * u, 20.8f * u)
                    cubicTo(8.4f * u, 20.8f * u, 5.6f * u, 18.2f * u, 5.6f * u, 14.4f * u)
                    cubicTo(5.6f * u, 11.4f * u, 7.3f * u, 9.2f * u, 8.8f * u, 7.8f * u)
                    cubicTo(8.8f * u, 9.8f * u, 9.8f * u, 10.8f * u, 10.8f * u, 10.2f * u)
                    cubicTo(11.6f * u, 7.8f * u, 12.2f * u, 5.4f * u, 12.6f * u, 3f * u)
                    close()
                }
                if (filled) {
                    drawPath(outerFlame, tint)
                } else {
                    drawPath(outerFlame, tint, style = stroke)
                    val innerTongue = Path().apply {
                        moveTo(12.2f * u, 12.8f * u)
                        cubicTo(14.2f * u, 14.4f * u, 14.4f * u, 17.8f * u, 12f * u, 18.4f * u)
                        cubicTo(9.8f * u, 17.8f * u, 10.2f * u, 14.8f * u, 12.2f * u, 12.8f * u)
                    }
                    drawPath(innerTongue, tint, style = thinStroke)
                }
            }

            IronIconType.BODY_SCALE -> {
                // Sheet 03 WEIGHT SCALE: rounded square scale with top semicircle dial + pointer
                drawRoundRect(tint, Offset(4f * u, 4f * u), Size(16f * u, 16f * u), CornerRadius(3f * u), style = stroke)
                drawArc(tint, 180f, 180f, false, Offset(7.4f * u, 7.2f * u), Size(9.2f * u, 6.2f * u), style = thinStroke)
                drawLine(tint, Offset(7.4f * u, 10.3f * u), Offset(16.6f * u, 10.3f * u), strokeWidth = thinStroke.width)
                drawLine(tint, Offset(12f * u, 10.3f * u), Offset(14.4f * u, 7.9f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            IronIconType.HEIGHT_RULER -> {
                // Sheet 03 HEIGHT RULER: graduated ruler bar + double vertical arrow
                drawRoundRect(tint, Offset(4.8f * u, 3.8f * u), Size(5.6f * u, 16.4f * u), CornerRadius(1.1f * u), style = stroke)
                for (y in listOf(7.2f, 10.4f, 13.6f, 16.8f)) {
                    drawLine(tint, Offset(5f * u, y * u), Offset(7.8f * u, y * u), strokeWidth = thinStroke.width, cap = StrokeCap.Round)
                }
                drawLine(tint, Offset(16.2f * u, 4.4f * u), Offset(16.2f * u, 19.6f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(14f * u, 6.8f * u), Offset(16.2f * u, 4.4f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(18.4f * u, 6.8f * u), Offset(16.2f * u, 4.4f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(14f * u, 17.2f * u), Offset(16.2f * u, 19.6f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(18.4f * u, 17.2f * u), Offset(16.2f * u, 19.6f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            IronIconType.STEPS -> {
                // Sheet 03 ACTIVITY / STEPS: running sneaker with motion trails
                val shoe = Path().apply {
                    moveTo(5.6f * u, 14.5f * u)
                    lineTo(8.6f * u, 7.6f * u)
                    cubicTo(9.8f * u, 9.6f * u, 12.2f * u, 10.6f * u, 14.8f * u, 11.4f * u)
                    cubicTo(17.8f * u, 12.2f * u, 19.8f * u, 13.8f * u, 19.6f * u, 16.4f * u)
                    lineTo(6.2f * u, 16.4f * u)
                    close()
                }
                drawPath(shoe, tint, style = stroke)
                drawLine(tint, Offset(3.2f * u, 19.2f * u), Offset(18.8f * u, 19.2f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(2.8f * u, 11.8f * u), Offset(5.2f * u, 11.8f * u), strokeWidth = thinStroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(3.4f * u, 9.4f * u), Offset(6f * u, 9.4f * u), strokeWidth = thinStroke.width, cap = StrokeCap.Round)
            }

            IronIconType.HEART_RATE -> {
                // Sheet 03 HEART RATE: heart with ECG pulse wave
                val heart = Path().apply {
                    moveTo(12f * u, 19.8f * u)
                    cubicTo(5.4f * u, 15.2f * u, 3.6f * u, 11.4f * u, 3.6f * u, 8.2f * u)
                    cubicTo(3.6f * u, 5.6f * u, 5.6f * u, 3.8f * u, 8.2f * u, 3.8f * u)
                    cubicTo(9.8f * u, 3.8f * u, 11.2f * u, 4.8f * u, 12f * u, 6.4f * u)
                    cubicTo(12.8f * u, 4.8f * u, 14.2f * u, 3.8f * u, 15.8f * u, 3.8f * u)
                    cubicTo(18.4f * u, 3.8f * u, 20.4f * u, 5.6f * u, 20.4f * u, 8.2f * u)
                    cubicTo(20.4f * u, 11.4f * u, 18.6f * u, 15.2f * u, 12f * u, 19.8f * u)
                    close()
                }
                drawPath(heart, tint, style = stroke)
                val ecg = Path().apply {
                    moveTo(3.4f * u, 11.8f * u)
                    lineTo(8.2f * u, 11.8f * u)
                    lineTo(9.8f * u, 8.8f * u)
                    lineTo(12.4f * u, 14.8f * u)
                    lineTo(14.2f * u, 10.6f * u)
                    lineTo(15.6f * u, 11.8f * u)
                    lineTo(20.6f * u, 11.8f * u)
                }
                drawPath(ecg, tint, style = thinStroke)
            }

            IronIconType.WATCH -> {
                // Sheet 03 SMARTWATCH / SYNC: square watch face + straps + sync arrows inside
                drawRoundRect(tint, Offset(6.6f * u, 6.6f * u), Size(10.8f * u, 10.8f * u), CornerRadius(2.6f * u), style = stroke)
                drawLine(tint, Offset(9.2f * u, 3.4f * u), Offset(14.8f * u, 3.4f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(9.2f * u, 3.4f * u), Offset(8.8f * u, 6.6f * u), strokeWidth = thinStroke.width)
                drawLine(tint, Offset(14.8f * u, 3.4f * u), Offset(15.2f * u, 6.6f * u), strokeWidth = thinStroke.width)
                drawLine(tint, Offset(9.2f * u, 20.6f * u), Offset(14.8f * u, 20.6f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(9.2f * u, 20.6f * u), Offset(8.8f * u, 17.4f * u), strokeWidth = thinStroke.width)
                drawLine(tint, Offset(14.8f * u, 20.6f * u), Offset(15.2f * u, 17.4f * u), strokeWidth = thinStroke.width)
                drawArc(tint, -60f, 150f, false, Offset(9.2f * u, 9.2f * u), Size(5.6f * u, 5.6f * u), style = thinStroke)
                drawArc(tint, 120f, 150f, false, Offset(9.2f * u, 9.2f * u), Size(5.6f * u, 5.6f * u), style = thinStroke)
            }

            IronIconType.SLEEP, IronIconType.MOON -> {
                // Sheet 03 SLEEP TRACKER: crescent moon + two sparkle stars
                val moon = Path().apply {
                    moveTo(14.8f * u, 4.4f * u)
                    cubicTo(9.8f * u, 4.4f * u, 6f * u, 8.2f * u, 6f * u, 13f * u)
                    cubicTo(6f * u, 17.4f * u, 9.4f * u, 20.4f * u, 13.8f * u, 20.4f * u)
                    cubicTo(16.2f * u, 20.4f * u, 18.2f * u, 19.4f * u, 19.4f * u, 18f * u)
                    cubicTo(14.4f * u, 18f * u, 11.2f * u, 14.6f * u, 11.2f * u, 10.2f * u)
                    cubicTo(11.2f * u, 7.6f * u, 12.6f * u, 5.6f * u, 14.8f * u, 4.4f * u)
                    close()
                }
                if (filled) drawPath(moon, tint) else drawPath(moon, tint, style = stroke)
                // Little sparkle stars
                drawLine(tint, Offset(18.2f * u, 5.4f * u), Offset(18.2f * u, 8.6f * u), strokeWidth = thinStroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(16.6f * u, 7f * u), Offset(19.8f * u, 7f * u), strokeWidth = thinStroke.width, cap = StrokeCap.Round)
                drawCircle(tint, radius = 0.8f * u, center = Offset(15.6f * u, 10.6f * u))
            }

            IronIconType.WATER_DROP -> {
                // Sheet 03 WATER TRACKER: teardrop with subtle inner reflection curve
                val drop = Path().apply {
                    moveTo(12f * u, 3.4f * u)
                    cubicTo(12f * u, 3.4f * u, 18.4f * u, 10.6f * u, 18.4f * u, 14.8f * u)
                    cubicTo(18.4f * u, 18.4f * u, 15.6f * u, 20.8f * u, 12f * u, 20.8f * u)
                    cubicTo(8.4f * u, 20.8f * u, 5.6f * u, 18.4f * u, 5.6f * u, 14.8f * u)
                    cubicTo(5.6f * u, 10.6f * u, 12f * u, 3.4f * u, 12f * u, 3.4f * u)
                    close()
                }
                if (filled) drawPath(drop, tint) else drawPath(drop, tint, style = stroke)
                if (!filled) {
                    drawArc(tint, 120f, 65f, false, Offset(8.4f * u, 11.8f * u), Size(6.4f * u, 6.4f * u), style = thinStroke)
                }
            }

            IronIconType.SNOWFLAKE -> {
                // 16h Streak Freeze crystalline snowflake
                val cx = 12f * u
                val cy = 12f * u
                for (i in 0 until 6) {
                    val rad = (i * 60.0) * PI / 180.0
                    val x2 = cx + (8.4f * u * cos(rad)).toFloat()
                    val y2 = cy + (8.4f * u * sin(rad)).toFloat()
                    drawLine(tint, Offset(cx, cy), Offset(x2, y2), strokeWidth = stroke.width, cap = StrokeCap.Round)
                    val bx = cx + (5.4f * u * cos(rad)).toFloat()
                    val by = cy + (5.4f * u * sin(rad)).toFloat()
                    for (side in listOf(-40.0, 40.0)) {
                        val bRad = (i * 60.0 + side) * PI / 180.0
                        val tx = bx + (2.5f * u * cos(bRad)).toFloat()
                        val ty = by + (2.5f * u * sin(bRad)).toFloat()
                        drawLine(tint, Offset(bx, by), Offset(tx, ty), strokeWidth = thinStroke.width, cap = StrokeCap.Round)
                    }
                }
            }

            IronIconType.HOLIDAY -> {
                // Holiday timeout sun + beach umbrella / horizon
                drawArc(tint, 180f, 180f, false, Offset(4.2f * u, 4.6f * u), Size(15.6f * u, 11.4f * u), style = stroke)
                drawLine(tint, Offset(4.2f * u, 10.3f * u), Offset(19.8f * u, 10.3f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(12f * u, 10.3f * u), Offset(12f * u, 19.6f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(6f * u, 19.6f * u), Offset(18f * u, 19.6f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            // 04 / DIET, DRINKS & SUPPLEMENTS
            IronIconType.ENERGY_CAN -> {
                drawRoundRect(tint, Offset(6.6f * u, 4.4f * u), Size(10.8f * u, 15.8f * u), CornerRadius(2.4f * u), style = stroke)
                drawLine(tint, Offset(8f * u, 7.2f * u), Offset(16f * u, 7.2f * u), strokeWidth = thinStroke.width, cap = StrokeCap.Round)
                val bolt = Path().apply {
                    moveTo(13f * u, 9.4f * u)
                    lineTo(9.8f * u, 13.6f * u)
                    lineTo(12.2f * u, 13.6f * u)
                    lineTo(11f * u, 17.6f * u)
                    lineTo(14.4f * u, 12.8f * u)
                    lineTo(12f * u, 12.8f * u)
                    close()
                }
                drawPath(bolt, tint)
            }

            IronIconType.MILK_BOTTLE -> {
                val bottle = Path().apply {
                    moveTo(9.2f * u, 3.6f * u)
                    lineTo(14.8f * u, 3.6f * u)
                    lineTo(14.8f * u, 6.4f * u)
                    lineTo(17.2f * u, 9.6f * u)
                    lineTo(17.2f * u, 19.8f * u)
                    lineTo(6.8f * u, 19.8f * u)
                    lineTo(6.8f * u, 9.6f * u)
                    lineTo(9.2f * u, 6.4f * u)
                    close()
                }
                drawPath(bottle, tint, style = stroke)
                drawLine(tint, Offset(7.2f * u, 13.6f * u), Offset(16.8f * u, 13.6f * u), strokeWidth = thinStroke.width)
            }

            IronIconType.COFFEE_CUP -> {
                // Sheet 04 COFFEE / DRINK: cup + saucer + 3 steam wisps
                val cup = Path().apply {
                    moveTo(5.4f * u, 9.8f * u)
                    lineTo(16.2f * u, 9.8f * u)
                    lineTo(15.2f * u, 16.4f * u)
                    cubicTo(14.8f * u, 18.2f * u, 13.2f * u, 19f * u, 10.8f * u, 19f * u)
                    cubicTo(8.4f * u, 19f * u, 6.8f * u, 18.2f * u, 6.4f * u, 16.4f * u)
                    close()
                }
                drawPath(cup, tint, style = stroke)
                drawArc(tint, -90f, 180f, false, Offset(14.8f * u, 11f * u), Size(4.6f * u, 4.8f * u), style = stroke)
                drawLine(tint, Offset(4.4f * u, 20.6f * u), Offset(17.4f * u, 20.6f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(8f * u, 7.2f * u), Offset(8.5f * u, 4.4f * u), strokeWidth = thinStroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(10.8f * u, 7.2f * u), Offset(11.3f * u, 4.4f * u), strokeWidth = thinStroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(13.6f * u, 7.2f * u), Offset(14.1f * u, 4.4f * u), strokeWidth = thinStroke.width, cap = StrokeCap.Round)
            }

            IronIconType.SHAKER_CUP -> {
                // Sheet 04 PROTEIN / MACRO: shaker bottle with cap
                val cup = Path().apply {
                    moveTo(6.8f * u, 7.6f * u)
                    lineTo(17.2f * u, 7.6f * u)
                    lineTo(15.8f * u, 20.2f * u)
                    lineTo(8.2f * u, 20.2f * u)
                    close()
                }
                drawPath(cup, tint, style = stroke)
                drawLine(tint, Offset(5.6f * u, 7.6f * u), Offset(18.4f * u, 7.6f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawRoundRect(tint, Offset(9.2f * u, 3.8f * u), Size(5.6f * u, 3.8f * u), CornerRadius(1.1f * u), style = stroke)
            }

            IronIconType.APPLE -> {
                // Sheet 04 APPLE / NUTRITION
                val apple = Path().apply {
                    moveTo(12f * u, 8.2f * u)
                    cubicTo(14.8f * u, 6.2f * u, 18.8f * u, 8.4f * u, 18.4f * u, 13.4f * u)
                    cubicTo(18f * u, 17.8f * u, 15.6f * u, 20.4f * u, 13.4f * u, 20.4f * u)
                    cubicTo(12.6f * u, 20.4f * u, 12.2f * u, 19.9f * u, 12f * u, 19.9f * u)
                    cubicTo(11.8f * u, 19.9f * u, 11.4f * u, 20.4f * u, 10.6f * u, 20.4f * u)
                    cubicTo(8.4f * u, 20.4f * u, 6f * u, 17.8f * u, 5.6f * u, 13.4f * u)
                    cubicTo(5.2f * u, 8.4f * u, 9.2f * u, 6.2f * u, 12f * u, 8.2f * u)
                    close()
                }
                drawPath(apple, tint, style = stroke)
                drawLine(tint, Offset(12f * u, 7.6f * u), Offset(13.2f * u, 4f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            IronIconType.CAPSULE -> {
                drawRoundRect(tint, Offset(4f * u, 7.5f * u), Size(16f * u, 9f * u), CornerRadius(4.5f * u), style = stroke)
                drawLine(tint, Offset(12f * u, 7.8f * u), Offset(12f * u, 16.2f * u), strokeWidth = stroke.width)
                if (filled) {
                    drawRoundRect(tint, Offset(4.5f * u, 8f * u), Size(7.5f * u, 8f * u), CornerRadius(4f * u))
                }
            }

            IronIconType.SWAP -> {
                // Sheet 04 SWAP MEAL: two opposing horizontal arrows
                drawLine(tint, Offset(4.5f * u, 8.5f * u), Offset(19.5f * u, 8.5f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(15.8f * u, 5f * u), Offset(19.5f * u, 8.5f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(15.8f * u, 12f * u), Offset(19.5f * u, 8.5f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(19.5f * u, 15.5f * u), Offset(4.5f * u, 15.5f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(8.2f * u, 12f * u), Offset(4.5f * u, 15.5f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(8.2f * u, 19f * u), Offset(4.5f * u, 15.5f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            // 05 / SOCIAL, SYSTEM & UTILITY
            IronIconType.HEART, IronIconType.HEART_FILLED -> {
                val heart = Path().apply {
                    moveTo(12f * u, 20f * u)
                    cubicTo(5.2f * u, 15.2f * u, 3.2f * u, 11.4f * u, 3.2f * u, 8.2f * u)
                    cubicTo(3.2f * u, 5.4f * u, 5.4f * u, 3.6f * u, 8f * u, 3.6f * u)
                    cubicTo(9.8f * u, 3.6f * u, 11.2f * u, 4.6f * u, 12f * u, 6.2f * u)
                    cubicTo(12.8f * u, 4.6f * u, 14.2f * u, 3.6f * u, 16f * u, 3.6f * u)
                    cubicTo(18.6f * u, 3.6f * u, 20.8f * u, 5.4f * u, 20.8f * u, 8.2f * u)
                    cubicTo(20.8f * u, 11.4f * u, 18.8f * u, 15.2f * u, 12f * u, 20f * u)
                    close()
                }
                if (type == IronIconType.HEART_FILLED || filled) drawPath(heart, tint) else drawPath(heart, tint, style = stroke)
            }

            IronIconType.COMMENT -> {
                val bubble = Path().apply {
                    moveTo(4f * u, 6.2f * u)
                    quadraticTo(4f * u, 4.2f * u, 6.2f * u, 4.2f * u)
                    lineTo(17.8f * u, 4.2f * u)
                    quadraticTo(20f * u, 4.2f * u, 20f * u, 6.2f * u)
                    lineTo(20f * u, 14.8f * u)
                    quadraticTo(20f * u, 16.8f * u, 17.8f * u, 16.8f * u)
                    lineTo(10f * u, 16.8f * u)
                    lineTo(5.5f * u, 20.2f * u)
                    lineTo(6.2f * u, 16.8f * u)
                    quadraticTo(4f * u, 16.8f * u, 4f * u, 14.8f * u)
                    close()
                }
                drawPath(bubble, tint, style = stroke)
            }

            IronIconType.SHARE -> {
                drawLine(tint, Offset(12f * u, 15f * u), Offset(12f * u, 4f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(7.8f * u, 8.2f * u), Offset(12f * u, 4f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(16.2f * u, 8.2f * u), Offset(12f * u, 4f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                val tray = Path().apply {
                    moveTo(5f * u, 13.5f * u)
                    lineTo(5f * u, 18.8f * u)
                    quadraticTo(5f * u, 20f * u, 6.4f * u, 20f * u)
                    lineTo(17.6f * u, 20f * u)
                    quadraticTo(19f * u, 20f * u, 19f * u, 18.8f * u)
                    lineTo(19f * u, 13.5f * u)
                }
                drawPath(tray, tint, style = stroke)
            }

            IronIconType.COPY -> {
                drawRoundRect(tint, Offset(8.5f * u, 8.5f * u), Size(11.5f * u, 11.5f * u), CornerRadius(2f * u), style = stroke)
                val back = Path().apply {
                    moveTo(6f * u, 15.5f * u)
                    lineTo(5.2f * u, 15.5f * u)
                    quadraticTo(4f * u, 15.5f * u, 4f * u, 14.2f * u)
                    lineTo(4f * u, 5.2f * u)
                    quadraticTo(4f * u, 4f * u, 5.2f * u, 4f * u)
                    lineTo(14.2f * u, 4f * u)
                    quadraticTo(15.5f * u, 4f * u, 15.5f * u, 5.2f * u)
                    lineTo(15.5f * u, 6f * u)
                }
                drawPath(back, tint, style = stroke)
            }

            IronIconType.VIDEO_REEL -> {
                drawRoundRect(tint, Offset(3.5f * u, 4.5f * u), Size(17f * u, 15f * u), CornerRadius(3f * u), style = stroke)
                val tri = Path().apply {
                    moveTo(10f * u, 9f * u)
                    lineTo(16f * u, 12f * u)
                    lineTo(10f * u, 15f * u)
                    close()
                }
                drawPath(tri, tint)
            }

            IronIconType.CAMERA -> {
                drawRoundRect(tint, Offset(3.5f * u, 7f * u), Size(17f * u, 12.5f * u), CornerRadius(2.6f * u), style = stroke)
                drawLine(tint, Offset(8.5f * u, 7f * u), Offset(10f * u, 4.5f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(10f * u, 4.5f * u), Offset(14f * u, 4.5f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(14f * u, 4.5f * u), Offset(15.5f * u, 7f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawCircle(tint, radius = 3.2f * u, center = Offset(12f * u, 13.2f * u), style = stroke)
            }

            IronIconType.LOCK -> {
                // Sheet 05 LOCK / PASSWORD: padlock with keyhole
                drawRoundRect(tint, Offset(5.4f * u, 10.6f * u), Size(13.2f * u, 9.4f * u), CornerRadius(2.2f * u), style = stroke)
                drawArc(tint, 180f, 180f, false, Offset(8f * u, 4.2f * u), Size(8f * u, 9.5f * u), style = stroke)
                drawCircle(tint, radius = 1.1f * u, center = Offset(12f * u, 14.5f * u))
                drawLine(tint, Offset(12f * u, 15.2f * u), Offset(12f * u, 17.2f * u), strokeWidth = thinStroke.width, cap = StrokeCap.Round)
            }

            IronIconType.EMAIL -> {
                // Sheet 05 EMAIL: crisp envelope
                drawRoundRect(tint, Offset(3.6f * u, 5.8f * u), Size(16.8f * u, 12.4f * u), CornerRadius(2f * u), style = stroke)
                val flap = Path().apply {
                    moveTo(4.2f * u, 6.8f * u)
                    lineTo(12f * u, 12.8f * u)
                    lineTo(19.8f * u, 6.8f * u)
                }
                drawPath(flap, tint, style = stroke)
            }

            IronIconType.PHONE -> {
                // Sheet 05 PHONE: sleek smartphone rectangle + home indicator bar
                drawRoundRect(tint, Offset(6.8f * u, 3.6f * u), Size(10.4f * u, 16.8f * u), CornerRadius(2.2f * u), style = stroke)
                drawLine(tint, Offset(10.4f * u, 17.6f * u), Offset(13.6f * u, 17.6f * u), strokeWidth = thinStroke.width, cap = StrokeCap.Round)
            }

            IronIconType.CALENDAR -> {
                // Sheet 05 CALENDAR / DOB
                drawRoundRect(tint, Offset(4.2f * u, 5.4f * u), Size(15.6f * u, 14.6f * u), CornerRadius(2.2f * u), style = stroke)
                drawLine(tint, Offset(4.2f * u, 9.8f * u), Offset(19.8f * u, 9.8f * u), strokeWidth = stroke.width)
                drawLine(tint, Offset(8.4f * u, 3.6f * u), Offset(8.4f * u, 6.8f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(15.6f * u, 3.6f * u), Offset(15.6f * u, 6.8f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            IronIconType.EDIT -> {
                // Sheet 05 EDIT / MODIFY: diagonal pencil
                val pencil = Path().apply {
                    moveTo(15.8f * u, 4.4f * u)
                    lineTo(19.6f * u, 8.2f * u)
                    lineTo(8.8f * u, 19f * u)
                    lineTo(4.4f * u, 19.6f * u)
                    lineTo(5f * u, 15.2f * u)
                    close()
                }
                drawPath(pencil, tint, style = stroke)
                drawLine(tint, Offset(13.8f * u, 6.4f * u), Offset(17.6f * u, 10.2f * u), strokeWidth = thinStroke.width)
            }

            IronIconType.SHIELD -> {
                // Sheet 05 PRIVACY: shield with miniature padlock inside
                val shield = Path().apply {
                    moveTo(12f * u, 3.6f * u)
                    lineTo(19f * u, 6.2f * u)
                    lineTo(19f * u, 11.8f * u)
                    cubicTo(19f * u, 16.2f * u, 15.8f * u, 19.2f * u, 12f * u, 20.6f * u)
                    cubicTo(8.2f * u, 19.2f * u, 5f * u, 16.2f * u, 5f * u, 11.8f * u)
                    lineTo(5f * u, 6.2f * u)
                    close()
                }
                drawPath(shield, tint, style = stroke)
                drawRoundRect(tint, Offset(9.2f * u, 11.2f * u), Size(5.6f * u, 4.6f * u), CornerRadius(1f * u), style = thinStroke)
                drawArc(tint, 180f, 180f, false, Offset(10.2f * u, 8.4f * u), Size(3.6f * u, 4.2f * u), style = thinStroke)
            }

            IronIconType.PLUS -> {
                drawLine(tint, Offset(12f * u, 5f * u), Offset(12f * u, 19f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(5f * u, 12f * u), Offset(19f * u, 12f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            IronIconType.MINUS -> {
                drawLine(tint, Offset(5f * u, 12f * u), Offset(19f * u, 12f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            IronIconType.CHECK -> {
                val p = Path().apply {
                    moveTo(5f * u, 12.4f * u)
                    lineTo(9.8f * u, 17.2f * u)
                    lineTo(19.2f * u, 7.2f * u)
                }
                drawPath(p, tint, style = stroke)
            }

            IronIconType.CLOSE -> {
                drawLine(tint, Offset(6f * u, 6f * u), Offset(18f * u, 18f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(18f * u, 6f * u), Offset(6f * u, 18f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            IronIconType.BACK -> {
                drawLine(tint, Offset(19f * u, 12f * u), Offset(5.5f * u, 12f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(11.5f * u, 6f * u), Offset(5.5f * u, 12f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(11.5f * u, 18f * u), Offset(5.5f * u, 12f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            IronIconType.ARROW_RIGHT -> {
                drawLine(tint, Offset(5f * u, 12f * u), Offset(18.5f * u, 12f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(12.5f * u, 6f * u), Offset(18.5f * u, 12f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(12.5f * u, 18f * u), Offset(18.5f * u, 12f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            IronIconType.SEND -> {
                val plane = Path().apply {
                    moveTo(3.5f * u, 11.5f * u)
                    lineTo(20.5f * u, 4.2f * u)
                    lineTo(14.8f * u, 20.2f * u)
                    lineTo(11.2f * u, 13.8f * u)
                    close()
                }
                drawPath(plane, tint, style = stroke)
            }

            IronIconType.SUN -> {
                drawCircle(tint, radius = 4.4f * u, center = Offset(12f * u, 12f * u), style = stroke)
                for (i in 0 until 8) {
                    val rad = (i * 45.0) * PI / 180.0
                    val x1 = 12f * u + (7f * u * cos(rad)).toFloat()
                    val y1 = 12f * u + (7f * u * sin(rad)).toFloat()
                    val x2 = 12f * u + (9.4f * u * cos(rad)).toFloat()
                    val y2 = 12f * u + (9.4f * u * sin(rad)).toFloat()
                    drawLine(tint, Offset(x1, y1), Offset(x2, y2), strokeWidth = stroke.width, cap = StrokeCap.Round)
                }
            }

            IronIconType.LOGOUT -> {
                val door = Path().apply {
                    moveTo(10.5f * u, 4.5f * u)
                    lineTo(5.5f * u, 4.5f * u)
                    quadraticTo(4.2f * u, 4.5f * u, 4.2f * u, 5.8f * u)
                    lineTo(4.2f * u, 18.2f * u)
                    quadraticTo(4.2f * u, 19.5f * u, 5.5f * u, 19.5f * u)
                    lineTo(10.5f * u, 19.5f * u)
                }
                drawPath(door, tint, style = stroke)
                drawLine(tint, Offset(10f * u, 12f * u), Offset(20f * u, 12f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(16f * u, 8f * u), Offset(20f * u, 12f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(16f * u, 16f * u), Offset(20f * u, 12f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            IronIconType.WARNING -> {
                val tri = Path().apply {
                    moveTo(12f * u, 4f * u)
                    lineTo(20.5f * u, 19.2f * u)
                    lineTo(3.5f * u, 19.2f * u)
                    close()
                }
                drawPath(tri, tint, style = stroke)
                drawLine(tint, Offset(12f * u, 9.5f * u), Offset(12f * u, 14f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawCircle(tint, radius = 1f * u, center = Offset(12f * u, 16.8f * u))
            }

            IronIconType.TRASH -> {
                drawLine(tint, Offset(4.5f * u, 6.8f * u), Offset(19.5f * u, 6.8f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(9.2f * u, 4.2f * u), Offset(14.8f * u, 4.2f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawRoundRect(tint, Offset(6.5f * u, 6.8f * u), Size(11f * u, 13.2f * u), CornerRadius(1.8f * u), style = stroke)
                drawLine(tint, Offset(10f * u, 10.5f * u), Offset(10f * u, 16.5f * u), strokeWidth = thinStroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(14f * u, 10.5f * u), Offset(14f * u, 16.5f * u), strokeWidth = thinStroke.width, cap = StrokeCap.Round)
            }

            IronIconType.CHEVRON_UP -> {
                drawLine(tint, Offset(6.5f * u, 14.8f * u), Offset(12f * u, 9.2f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(17.5f * u, 14.8f * u), Offset(12f * u, 9.2f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            IronIconType.CHEVRON_DOWN -> {
                drawLine(tint, Offset(6.5f * u, 9.2f * u), Offset(12f * u, 14.8f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
                drawLine(tint, Offset(17.5f * u, 9.2f * u), Offset(12f * u, 14.8f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            IronIconType.EYE -> {
                val eye = Path().apply {
                    moveTo(2.5f * u, 12f * u)
                    cubicTo(5.2f * u, 6.8f * u, 8.6f * u, 5.2f * u, 12f * u, 5.2f * u)
                    cubicTo(15.4f * u, 5.2f * u, 18.8f * u, 6.8f * u, 21.5f * u, 12f * u)
                    cubicTo(18.8f * u, 17.2f * u, 15.4f * u, 18.8f * u, 12f * u, 18.8f * u)
                    cubicTo(8.6f * u, 18.8f * u, 5.2f * u, 17.2f * u, 2.5f * u, 12f * u)
                    close()
                }
                drawPath(eye, tint, style = stroke)
                drawCircle(tint, radius = 2.8f * u, center = Offset(12f * u, 12f * u), style = stroke)
            }

            IronIconType.EYE_OFF -> {
                val eye = Path().apply {
                    moveTo(2.5f * u, 12f * u)
                    cubicTo(5.2f * u, 6.8f * u, 8.6f * u, 5.2f * u, 12f * u, 5.2f * u)
                    cubicTo(15.4f * u, 5.2f * u, 18.8f * u, 6.8f * u, 21.5f * u, 12f * u)
                    cubicTo(18.8f * u, 17.2f * u, 15.4f * u, 18.8f * u, 12f * u, 18.8f * u)
                    cubicTo(8.6f * u, 18.8f * u, 5.2f * u, 17.2f * u, 2.5f * u, 12f * u)
                    close()
                }
                drawPath(eye, tint, style = stroke)
                drawCircle(tint, radius = 2.6f * u, center = Offset(12f * u, 12f * u), style = thinStroke)
                drawLine(tint, Offset(4f * u, 20f * u), Offset(20f * u, 4f * u), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }

            else -> Unit
        }
    }
}
