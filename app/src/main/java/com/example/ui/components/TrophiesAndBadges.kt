package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BadgeShapeKind
import com.example.data.IronMilestoneBadge
import com.example.data.IronTrophyItem
import com.example.data.IronTrophyKind
import com.example.ui.theme.IronBronze
import com.example.ui.theme.IronDeepBlue
import com.example.ui.theme.IronGold
import com.example.ui.theme.IronJetBlack
import com.example.ui.theme.IronMonoFont
import com.example.ui.theme.IronSilver
import com.example.ui.theme.IronWhite
import com.example.ui.theme.LocalIronColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Stylized flat-vector Trophy artwork (strictly separated from the 25 Badges):
 * Bronze, Silver, Gold, Iron PR Trophy (with anvil), 3-Star Trophy, and 5-Star Master Trophy.
 */
@Composable
fun FlatVectorTrophyArtwork(
    kind: IronTrophyKind,
    unlocked: Boolean,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalIronColors.current
    val lockedColor = if (colors.isDark) Color(0xFF3A4050) else Color(0xFFCBD2DF)

    val mainFill = if (!unlocked) lockedColor else when (kind) {
        IronTrophyKind.BRONZE -> IronBronze
        IronTrophyKind.SILVER -> IronSilver
        IronTrophyKind.GOLD -> IronGold
        IronTrophyKind.IRON_PR_ANVIL -> IronDeepBlue
        IronTrophyKind.THREE_STAR -> Color(0xFF2563EB)
        IronTrophyKind.FIVE_STAR_MASTER -> Color(0xFF1E3A8A)
    }
    val accentFill = if (!unlocked) lockedColor.copy(alpha = 0.65f) else when (kind) {
        IronTrophyKind.BRONZE -> Color(0xFFE0A46C)
        IronTrophyKind.SILVER -> Color(0xFFE2E8F0)
        IronTrophyKind.GOLD -> Color(0xFFFDE68A)
        IronTrophyKind.IRON_PR_ANVIL -> IronGold
        IronTrophyKind.THREE_STAR -> IronGold
        IronTrophyKind.FIVE_STAR_MASTER -> IronGold
    }
    val baseFill = if (!unlocked) lockedColor.copy(alpha = 0.7f) else IronJetBlack

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = w * 0.045f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Handles (Left & Right)
        val leftHandle = Path().apply {
            moveTo(w * 0.28f, h * 0.24f)
            cubicTo(w * 0.10f, h * 0.24f, w * 0.12f, h * 0.50f, w * 0.30f, h * 0.48f)
        }
        val rightHandle = Path().apply {
            moveTo(w * 0.72f, h * 0.24f)
            cubicTo(w * 0.90f, h * 0.24f, w * 0.88f, h * 0.50f, w * 0.70f, h * 0.48f)
        }
        drawPath(leftHandle, mainFill, style = stroke)
        drawPath(rightHandle, mainFill, style = stroke)

        // Cup Body
        val cup = Path().apply {
            moveTo(w * 0.26f, h * 0.16f)
            lineTo(w * 0.74f, h * 0.16f)
            lineTo(w * 0.68f, h * 0.48f)
            cubicTo(w * 0.66f, h * 0.60f, w * 0.34f, h * 0.60f, w * 0.32f, h * 0.48f)
            close()
        }
        drawPath(cup, mainFill)

        // Flat-vector highlight strip
        drawRoundRect(
            color = accentFill.copy(alpha = 0.35f),
            topLeft = Offset(w * 0.33f, h * 0.20f),
            size = Size(w * 0.08f, h * 0.28f),
            cornerRadius = CornerRadius(w * 0.04f)
        )

        // Stem & Pedestal Base
        drawRect(mainFill, topLeft = Offset(w * 0.44f, h * 0.57f), size = Size(w * 0.12f, h * 0.15f))
        drawRoundRect(
            color = baseFill,
            topLeft = Offset(w * 0.26f, h * 0.72f),
            size = Size(w * 0.48f, h * 0.12f),
            cornerRadius = CornerRadius(w * 0.04f)
        )
        drawRoundRect(
            color = accentFill,
            topLeft = Offset(w * 0.36f, h * 0.755f),
            size = Size(w * 0.28f, h * 0.05f),
            cornerRadius = CornerRadius(w * 0.02f)
        )

        // Center emblem depending on Trophy Kind
        when (kind) {
            IronTrophyKind.IRON_PR_ANVIL -> {
                // Crisp flat-vector anvil silhouette in center of cup
                val anvil = Path().apply {
                    moveTo(w * 0.36f, h * 0.30f)
                    lineTo(w * 0.64f, h * 0.30f)
                    lineTo(w * 0.60f, h * 0.38f)
                    lineTo(w * 0.56f, h * 0.38f)
                    lineTo(w * 0.59f, h * 0.45f)
                    lineTo(w * 0.41f, h * 0.45f)
                    lineTo(w * 0.44f, h * 0.38f)
                    lineTo(w * 0.39f, h * 0.38f)
                    close()
                }
                drawPath(anvil, accentFill)
            }
            IronTrophyKind.THREE_STAR -> {
                drawFlatStar(Offset(w * 0.50f, h * 0.33f), w * 0.075f, accentFill)
                drawFlatStar(Offset(w * 0.37f, h * 0.39f), w * 0.055f, accentFill)
                drawFlatStar(Offset(w * 0.63f, h * 0.39f), w * 0.055f, accentFill)
            }
            IronTrophyKind.FIVE_STAR_MASTER -> {
                drawFlatStar(Offset(w * 0.50f, h * 0.27f), w * 0.065f, accentFill)
                drawFlatStar(Offset(w * 0.38f, h * 0.34f), w * 0.052f, accentFill)
                drawFlatStar(Offset(w * 0.62f, h * 0.34f), w * 0.052f, accentFill)
                drawFlatStar(Offset(w * 0.43f, h * 0.44f), w * 0.050f, accentFill)
                drawFlatStar(Offset(w * 0.57f, h * 0.44f), w * 0.050f, accentFill)
            }
            else -> {
                drawFlatStar(Offset(w * 0.50f, h * 0.35f), w * 0.095f, accentFill)
            }
        }
    }
}

/**
 * Stylized flat-vector Milestone Badge artwork (Shield, Star, or Medal) for the 25 Badges collection.
 */
@Composable
fun FlatVectorBadgeArtwork(
    shape: BadgeShapeKind,
    accentColor: Color,
    unlocked: Boolean,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalIronColors.current
    val fill = if (unlocked) accentColor else if (colors.isDark) Color(0xFF2D3342) else Color(0xFFD5DAE5)
    val inner = if (unlocked) IronWhite else if (colors.isDark) Color(0xFF6B7280) else Color(0xFF94A3B8)

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        when (shape) {
            BadgeShapeKind.SHIELD -> {
                val shield = Path().apply {
                    moveTo(w * 0.50f, h * 0.08f)
                    lineTo(w * 0.86f, h * 0.22f)
                    lineTo(w * 0.82f, h * 0.58f)
                    cubicTo(w * 0.78f, h * 0.76f, w * 0.60f, h * 0.88f, w * 0.50f, h * 0.93f)
                    cubicTo(w * 0.40f, h * 0.88f, w * 0.22f, h * 0.76f, w * 0.18f, h * 0.58f)
                    lineTo(w * 0.14f, h * 0.22f)
                    close()
                }
                drawPath(shield, fill)
                drawFlatStar(Offset(w * 0.50f, h * 0.48f), w * 0.16f, inner)
            }
            BadgeShapeKind.STAR -> {
                drawCircle(fill.copy(alpha = 0.16f), radius = w * 0.46f, center = Offset(w * 0.5f, h * 0.5f))
                drawFlatStar(Offset(w * 0.50f, h * 0.50f), w * 0.36f, fill)
                drawCircle(inner, radius = w * 0.09f, center = Offset(w * 0.5f, h * 0.5f))
            }
            BadgeShapeKind.MEDAL -> {
                // Top ribbon tails
                val ribbon = Path().apply {
                    moveTo(w * 0.32f, h * 0.10f)
                    lineTo(w * 0.68f, h * 0.10f)
                    lineTo(w * 0.58f, h * 0.44f)
                    lineTo(w * 0.42f, h * 0.44f)
                    close()
                }
                drawPath(ribbon, fill.copy(alpha = 0.72f))
                drawCircle(fill, radius = w * 0.30f, center = Offset(w * 0.50f, h * 0.62f))
                drawCircle(
                    color = inner,
                    radius = w * 0.20f,
                    center = Offset(w * 0.50f, h * 0.62f),
                    style = Stroke(width = w * 0.045f)
                )
                drawFlatStar(Offset(w * 0.50f, h * 0.62f), w * 0.11f, inner)
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFlatStar(
    center: Offset,
    outerRadius: Float,
    color: Color
) {
    val innerRadius = outerRadius * 0.46f
    val path = Path()
    for (i in 0 until 10) {
        val angle = (-90.0 + i * 36.0) * PI / 180.0
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}

/**
 * Clean Trophies (6) vs. 25 Badges Showcase Card used on Screen 22 (Profile).
 * Supports pinning up to 3 badges onto the athlete's profile.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrophiesAndBadgesShowcaseCard(
    trophies: List<IronTrophyItem>,
    badges: List<IronMilestoneBadge>,
    pinnedBadgeIds: List<String>,
    onTogglePinBadge: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalIronColors.current
    var showBadgesTab by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("All") }

    val unlockedTrophies = trophies.count { it.unlocked }
    val unlockedBadges = badges.count { it.unlocked }
    val categories = remember(badges) { listOf("All") + badges.map { it.category }.distinct() }
    val visibleBadges = remember(badges, selectedCategory) {
        if (selectedCategory == "All") badges else badges.filter { it.category == selectedCategory }
    }

    IronCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Trophies & Badges",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primaryText
                )
                Text(
                    text = "$unlockedTrophies/${trophies.size} Trophies • $unlockedBadges/${badges.size} Badges • Pin up to 3",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.secondaryText
                )
            }
            IronBadge(
                text = "${pinnedBadgeIds.size}/3 Pinned",
                containerColor = colors.accentTint,
                contentColor = colors.accent,
                borderColor = colors.accentBorder
            )
        }

        Spacer(Modifier.height(12.dp))

        IronSegmentedControl(
            options = listOf("Trophies (${trophies.size})", "25 Badges (${badges.size})"),
            selectedIndex = if (showBadgesTab) 1 else 0,
            onSelect = { showBadgesTab = it == 1 }
        )

        Spacer(Modifier.height(12.dp))

        if (!showBadgesTab) {
            // 6 Trophies Grid (2 rows × 3 columns)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                trophies.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { trophy ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (trophy.unlocked) colors.accentTint.copy(alpha = 0.55f) else colors.surfaceElevated,
                                border = BorderStroke(
                                    width = if (trophy.unlocked) 1.2.dp else 1.dp,
                                    color = if (trophy.unlocked) colors.accentBorder else colors.border
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("trophy_card_${trophy.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    FlatVectorTrophyArtwork(
                                        kind = trophy.kind,
                                        unlocked = trophy.unlocked,
                                        size = 42.dp
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = trophy.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.primaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = trophy.countLabel,
                                        fontFamily = IronMonoFont,
                                        fontSize = 10.sp,
                                        color = if (trophy.unlocked) colors.accent else colors.secondaryText,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Category filter pills for the 25 Badges
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEach { cat ->
                    val sel = cat == selectedCategory
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (sel) colors.buttonBg else colors.surfaceElevated,
                        border = BorderStroke(1.dp, if (sel) colors.buttonBg else colors.border),
                        modifier = Modifier.clickable { selectedCategory = cat }
                    ) {
                        Text(
                            text = cat,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                            color = if (sel) colors.buttonFg else colors.primaryText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // 25 Flat-Vector Badges Grid (tap any badge to pin/unpin up to 3 on profile!)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                visibleBadges.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { badge ->
                            val isPinned = badge.id in pinnedBadgeIds
                            val tierColor = Color(badge.tierColorHex)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = when {
                                    isPinned -> colors.accentTint
                                    badge.unlocked -> colors.surface
                                    else -> colors.surfaceElevated
                                },
                                border = BorderStroke(
                                    width = if (isPinned) 1.5.dp else 1.dp,
                                    color = if (isPinned) colors.accent else colors.border
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onTogglePinBadge(badge.id) }
                                    .testTag("badge_tile_${badge.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(contentAlignment = Alignment.TopEnd) {
                                        FlatVectorBadgeArtwork(
                                            shape = badge.shape,
                                            accentColor = tierColor,
                                            unlocked = badge.unlocked,
                                            size = 34.dp
                                        )
                                        if (isPinned) {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.accent),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                IronIcon(IronIconType.CHECK, "Pinned", size = 8.dp, tint = IronWhite)
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(5.dp))
                                    Text(
                                        text = badge.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (badge.unlocked) FontWeight.Bold else FontWeight.Medium,
                                        color = if (badge.unlocked) colors.primaryText else colors.secondaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = if (isPinned) "Pinned" else badge.requirement,
                                        fontSize = 9.sp,
                                        lineHeight = 11.sp,
                                        color = if (isPinned) colors.accent else colors.subtleText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
