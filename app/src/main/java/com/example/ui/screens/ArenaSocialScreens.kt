package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.ArenaComment
import com.example.data.ArenaPost
import com.example.data.AthleteProfile
import com.example.data.BadgeIconKind
import com.example.data.ChatChannel
import com.example.data.ChatMessage
import com.example.data.FollowingRelation
import com.example.data.IronAchievementBadge
import com.example.data.TrophyArchive
import com.example.data.UserProfile
import com.example.data.WorkoutLog
import com.example.data.badgeDisplayLabel
import com.example.data.computeAchievementBadges
import com.example.data.daysUntilMonthReset
import com.example.data.formatWeightDelta
import com.example.data.sanitizeAthleteHandle
import com.example.ui.components.AthleteAvatarBadge
import com.example.ui.components.IronAnvilEmblem
import com.example.ui.components.IronBadge
import com.example.ui.components.IronCard
import com.example.ui.components.IronGoldTrophyArtwork
import com.example.ui.components.IronIcon
import com.example.ui.components.IronIconType
import com.example.ui.components.IronPrimaryButton
import com.example.ui.components.IronSecondaryButton
import com.example.ui.components.IronSegmentedControl
import com.example.ui.components.StreakProtectionDialog
import com.example.ui.components.WorkoutActivityHeatmapCard
import com.example.ui.theme.IronBronze
import com.example.ui.theme.IronGold
import com.example.ui.theme.IronGoldDeep
import com.example.ui.theme.IronGoldLight
import com.example.ui.theme.IronJetBlack
import com.example.ui.theme.IronMonoFont
import com.example.ui.theme.IronSilver
import com.example.ui.theme.IronWhite
import com.example.ui.theme.LocalIronColors
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private fun shareTextViaAndroidSheet(context: Context, subject: String, body: String) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share via IRON"))
}

@Composable
fun IronArenaScreen(
    currentUserId: String,
    profile: UserProfile,
    workoutLogs: List<WorkoutLog>,
    posts: List<ArenaPost>,
    leaderboard: List<AthleteProfile>,
    following: List<FollowingRelation>,
    archives: List<TrophyArchive>,
    communityChannels: List<ChatChannel>,
    dmChannels: List<ChatChannel>,
    selectedPostForComments: String?,
    activeComments: List<ArenaComment>,
    selectedChannel: ChatChannel?,
    activeMessages: List<ChatMessage>,
    externalPostExercisePrefill: Pair<String, Double>?,
    onConsumeExternalPostPrefill: () -> Unit,
    externalTransformationPrefill: Triple<String, String, String>?,
    onConsumeExternalTransformationPrefill: () -> Unit,
    externalProfileToOpen: AthleteProfile?,
    onConsumeExternalProfile: () -> Unit,
    onTogglePinnedBadge: (String) -> Unit,
    onToggleLike: (ArenaPost) -> Unit,
    onSharePost: (ArenaPost) -> Unit,
    onOpenComments: (String?) -> Unit,
    onAddComment: (String, String) -> Unit,
    onCloneSplit: (ArenaPost) -> Unit,
    onPublishMediaOrUpdate: (
        title: String,
        body: String,
        mediaUri: String?,
        mediaType: String,
        exerciseName: String?,
        liftDeltaKg: Double?
    ) -> Unit,
    onToggleFollow: (AthleteProfile, Boolean) -> Unit,
    onUpdateIdentity: (displayName: String, handle: String, bio: String, bannerUri: String, avatarUri: String) -> Unit,
    onToggleRestDay: (Int) -> Unit,
    onSetHolidayMode: (Boolean, Int) -> Unit,
    onOpenExerciseDetail: (exerciseName: String) -> Unit,
    onSelectChannel: (ChatChannel?) -> Unit,
    onStartDm: (AthleteProfile) -> Unit,
    onCreateGroupChat: (String) -> Unit,
    onSendMessage: (String) -> Unit
) {
    val colors = LocalIronColors.current
    val context = LocalContext.current
    var arenaTab by remember { mutableIntStateOf(0) } // 0 = Feed, 1 = Leaderboard & Badges, 2 = Chat & DM
    var leaderboardScope by remember { mutableIntStateOf(0) } // 0 = Global, 1 = Following
    var leaderboardMode by remember { mutableIntStateOf(0) } // 0 = Most Improved Lifts, 1 = Monthly Trophies
    var searchQuery by remember { mutableStateOf("") }
    var showNewPostDialog by remember { mutableStateOf(false) }
    var prefillExerciseName by remember { mutableStateOf("") }
    var prefillLiftDelta by remember { mutableStateOf("") }
    var prefillTitle by remember { mutableStateOf("") }
    var prefillCaption by remember { mutableStateOf("") }
    var prefillMediaUri by remember { mutableStateOf<String?>(null) }
    var showNewGroupDialog by remember { mutableStateOf(false) }
    var viewingProfile by remember { mutableStateOf<AthleteProfile?>(null) }
    var viewingMediaPost by remember { mutableStateOf<ArenaPost?>(null) }

    val myAchievementBadges = remember(profile, workoutLogs) {
        computeAchievementBadges(profile, workoutLogs)
    }

    // Open composer if triggered from Exercise Detail Window ("Post Clip")
    if (externalPostExercisePrefill != null) {
        prefillExerciseName = externalPostExercisePrefill.first
        prefillLiftDelta = if (externalPostExercisePrefill.second > 0.0) {
            String.format(Locale.US, "%.1f", externalPostExercisePrefill.second)
        } else ""
        prefillTitle = ""
        prefillCaption = ""
        prefillMediaUri = null
        showNewPostDialog = true
        onConsumeExternalPostPrefill()
    }

    // Open composer if triggered from Private Body Vault ("Share Day 1 vs Today to IRON Arena")
    if (externalTransformationPrefill != null) {
        prefillMediaUri = externalTransformationPrefill.first
        prefillTitle = externalTransformationPrefill.second
        prefillCaption = externalTransformationPrefill.third
        prefillExerciseName = "Transformation"
        prefillLiftDelta = ""
        arenaTab = 0
        showNewPostDialog = true
        onConsumeExternalTransformationPrefill()
    }

    // Open TikTok-style Athlete Profile if triggered externally (e.g. Home avatar or Exercise Leaderboard)
    if (externalProfileToOpen != null) {
        viewingProfile = externalProfileToOpen
        onConsumeExternalProfile()
    }

    val followingIds = remember(following) { following.map { it.targetUid }.toSet() }

    fun resolveAthleteForUser(uid: String, fallbackName: String): AthleteProfile {
        val fromBoard = leaderboard.firstOrNull { it.userId == uid }
        if (uid == currentUserId) {
            return (fromBoard ?: AthleteProfile(id = uid, userId = uid)).copy(
                displayName = profile.displayName,
                bio = profile.bio,
                goalPhase = profile.goalPhase,
                publicProfile = profile.publicProfile,
                hideWeightStats = profile.hideWeightStats,
                monthlyTrophies = profile.monthlyTrophies,
                lifetimeTrophies = profile.lifetimeTrophies,
                trophyMonthKey = profile.trophyMonthKey,
                totalLiftUpgradeKg = profile.totalLiftUpgradeKg,
                bestUpgradeExercise = profile.bestUpgradeExercise,
                bestUpgradeDeltaKg = profile.bestUpgradeDeltaKg,
                bestUpgradePercent = profile.bestUpgradePercent,
                exerciseUpgrades = profile.exerciseUpgrades,
                pinnedBadges = profile.pinnedBadges,
                streakDays = profile.streakDays,
                followingCount = following.size
            )
        }
        return fromBoard ?: AthleteProfile(id = uid, userId = uid, displayName = fallbackName)
    }

    if (selectedChannel != null) {
        ActiveChatRoomView(
            currentUserId = currentUserId,
            channel = selectedChannel,
            messages = activeMessages,
            onBack = { onSelectChannel(null) },
            onSend = onSendMessage
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("IRON Arena", style = MaterialTheme.typography.headlineLarge, color = colors.primaryText)
                        Text(
                            text = "Lift videos, profiles & Most Improved rankings",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.surfaceElevated,
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier
                                .clickable {
                                    viewingProfile = resolveAthleteForUser(currentUserId, profile.displayName)
                                }
                                .testTag("arena_my_profile_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IronIcon(IronIconType.PROFILE, "My Profile", size = 15.dp, tint = colors.primaryText)
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Profile", style = MaterialTheme.typography.labelMedium, color = colors.primaryText)
                            }
                        }

                        if (arenaTab == 0) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.buttonBg,
                                modifier = Modifier
                                    .clickable {
                                        prefillExerciseName = ""
                                        prefillLiftDelta = ""
                                        prefillTitle = ""
                                        prefillCaption = ""
                                        prefillMediaUri = null
                                        showNewPostDialog = true
                                    }
                                    .testTag("arena_new_post_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IronIcon(IronIconType.VIDEO_REEL, "Post video or photo", size = 15.dp, tint = colors.buttonFg)
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Post", style = MaterialTheme.typography.labelMedium, color = colors.buttonFg)
                                }
                            }
                        } else if (arenaTab == 2) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.buttonBg,
                                modifier = Modifier
                                    .clickable { showNewGroupDialog = true }
                                    .testTag("arena_new_group_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IronIcon(IronIconType.PLUS, "New group", size = 15.dp, tint = colors.buttonFg)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Group", style = MaterialTheme.typography.labelMedium, color = colors.buttonFg)
                                }
                            }
                        }
                    }
                }
            }

            item {
                IronSegmentedControl(
                    options = listOf("Feed", "Leaderboard", "Chat & DM"),
                    selectedIndex = arenaTab,
                    onSelect = { arenaTab = it }
                )
            }

            when (arenaTab) {
                0 -> {
                    // --- TAB 0: SOCIAL MEDIA FEED (LIFT VIDEOS, PHOTOS, PR CARDS, SPLITS) ---
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it.take(40) },
                            placeholder = { Text("Search athletes, lift clips, or splits") },
                            leadingIcon = {
                                IronIcon(IronIconType.SEARCH, "Search", size = 18.dp, tint = colors.secondaryText)
                            },
                            singleLine = true,
                            colors = ironTextFieldColors(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Discover Athletes strip (Tapping opens TikTok-Style Profile!)
                    val discoverAthletes = leaderboard.filter {
                        it.userId != currentUserId &&
                            (searchQuery.isBlank() || it.displayName.contains(searchQuery, ignoreCase = true))
                    }
                    if (discoverAthletes.isNotEmpty()) {
                        item {
                            Text("Athletes to Follow (Tap for Profile)", style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                        }
                        items(discoverAthletes.take(4), key = { "disc_${it.userId}" }) { athlete ->
                            val isFollowing = athlete.userId in followingIds
                            IronCard(
                                contentPadding = PaddingValues(12.dp),
                                onClick = { viewingProfile = athlete }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        AthleteAvatarBadge(name = athlete.displayName, size = 40.dp)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(athlete.displayName, style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                                            Text(
                                                text = if (athlete.totalLiftUpgradeKg > 0.0) {
                                                    "+${String.format(Locale.US, "%.1f", athlete.totalLiftUpgradeKg)} kg upgraded • ${athlete.followersCount} followers"
                                                } else {
                                                    "${athlete.followersCount} followers • ${athlete.monthlyTrophies} trophies"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.secondaryText
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        IconButton(
                                            onClick = {
                                                arenaTab = 2
                                                onStartDm(athlete)
                                            },
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            IronIcon(IronIconType.DM, "Message ${athlete.displayName}", size = 18.dp, tint = colors.primaryText)
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isFollowing) colors.surfaceElevated else colors.buttonBg,
                                            border = BorderStroke(1.dp, if (isFollowing) colors.border else colors.buttonBg),
                                            modifier = Modifier.clickable { onToggleFollow(athlete, isFollowing) }
                                        ) {
                                            Text(
                                                text = if (isFollowing) "Following" else "Follow",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isFollowing) colors.primaryText else colors.buttonFg,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val filteredPosts = posts.filter {
                        searchQuery.isBlank() ||
                            it.authorName.contains(searchQuery, ignoreCase = true) ||
                            it.title.contains(searchQuery, ignoreCase = true) ||
                            it.body.contains(searchQuery, ignoreCase = true) ||
                            it.exerciseName.contains(searchQuery, ignoreCase = true)
                    }

                    if (filteredPosts.isEmpty()) {
                        item {
                            IronCard(containerColor = colors.surfaceElevated) {
                                Text(
                                    text = "No Arena posts yet. Tap \"Post\" above to share a lifting photo or video clip, or share a PR Trophy Card from Training!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.secondaryText
                                )
                            }
                        }
                    } else {
                        items(filteredPosts, key = { it.id }) { post ->
                            ArenaPostCard(
                                post = post,
                                currentUserId = currentUserId,
                                onOpenAuthorProfile = {
                                    viewingProfile = resolveAthleteForUser(post.authorId, post.authorName)
                                },
                                onOpenMediaViewer = { viewingMediaPost = post },
                                onToggleLike = { onToggleLike(post) },
                                onOpenComments = { onOpenComments(post.id) },
                                onShare = {
                                    onSharePost(post)
                                    shareTextViaAndroidSheet(
                                        context = context,
                                        subject = "IRON Arena — ${post.title}",
                                        body = "${post.authorName} on IRON: ${post.title}\n${post.body}"
                                    )
                                },
                                onCloneSplit = { onCloneSplit(post) }
                            )
                        }
                    }
                }

                1 -> {
                    // --- TAB 1: REDESIGNED "MOST IMPROVED LIFT" LEADERBOARD ---
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            IronSegmentedControl(
                                options = listOf("Most Improved Lifts", "Monthly PR Trophies"),
                                selectedIndex = leaderboardMode,
                                onSelect = { leaderboardMode = it }
                            )
                            IronSegmentedControl(
                                options = listOf("Global Arena", "Following"),
                                selectedIndex = leaderboardScope,
                                onSelect = { leaderboardScope = it }
                            )
                        }
                    }

                    item {
                        IronCard(
                            containerColor = colors.goldTint,
                            borderColor = colors.goldBorder
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (leaderboardMode == 0) "Most Improved Lifters" else "Monthly PR Trophies",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = colors.primaryText
                                    )
                                    Text(
                                        text = if (leaderboardMode == 0) {
                                            "Ranked by total kg upgraded across lifts. Tap any athlete for their TikTok-style profile."
                                        } else {
                                            "Resets in ${daysUntilMonthReset()} days • New trophies only (Old archived)"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.secondaryText
                                    )
                                }
                                IronIcon(
                                    type = if (leaderboardMode == 0) IronIconType.TREND_UP else IronIconType.TROPHY,
                                    contentDescription = "Leaderboard metric",
                                    tint = IronGold,
                                    size = 24.dp,
                                    filled = leaderboardMode == 1
                                )
                            }
                        }
                    }

                    val rawScoped = if (leaderboardScope == 0) {
                        leaderboard
                    } else {
                        leaderboard.filter { it.userId == currentUserId || it.userId in followingIds }
                    }
                    val rankedBoard = if (leaderboardMode == 0) {
                        rawScoped.sortedWith(
                            compareByDescending<AthleteProfile> { it.totalLiftUpgradeKg }
                                .thenByDescending { it.bestUpgradePercent }
                                .thenByDescending { it.monthlyTrophies }
                        )
                    } else {
                        rawScoped.sortedByDescending { it.monthlyTrophies }
                    }

                    // Top 3 Podium
                    if (rankedBoard.isNotEmpty()) {
                        item {
                            IronCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    rankedBoard.getOrNull(1)?.let { second ->
                                        PodiumColumn(
                                            athlete = second,
                                            rank = 2,
                                            metricLabel = podiumMetricText(second, leaderboardMode),
                                            metal = IronSilver,
                                            onClick = { viewingProfile = second },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    PodiumColumn(
                                        athlete = rankedBoard[0],
                                        rank = 1,
                                        metricLabel = podiumMetricText(rankedBoard[0], leaderboardMode),
                                        metal = IronGold,
                                        isFirst = true,
                                        onClick = { viewingProfile = rankedBoard[0] },
                                        modifier = Modifier.weight(1f)
                                    )
                                    rankedBoard.getOrNull(2)?.let { third ->
                                        PodiumColumn(
                                            athlete = third,
                                            rank = 3,
                                            metricLabel = podiumMetricText(third, leaderboardMode),
                                            metal = IronBronze,
                                            onClick = { viewingProfile = third },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        itemsIndexed(rankedBoard, key = { _, a -> "lb_${a.userId}" }) { idx, athlete ->
                            val isMe = athlete.userId == currentUserId
                            IronCard(
                                containerColor = if (isMe) colors.goldTint else colors.surface,
                                borderColor = if (isMe) colors.goldBorder else colors.border,
                                onClick = { viewingProfile = athlete },
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "#${idx + 1}",
                                            fontFamily = IronMonoFont,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = if (idx == 0) IronGold else colors.secondaryText,
                                            modifier = Modifier.width(32.dp)
                                        )
                                        AthleteAvatarBadge(name = athlete.displayName, size = 38.dp)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = if (isMe) "${athlete.displayName} (You)" else athlete.displayName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = colors.primaryText
                                            )
                                            Text(
                                                text = if (leaderboardMode == 0 && athlete.bestUpgradeExercise.isNotBlank()) {
                                                    "Best: ${athlete.bestUpgradeExercise} +${String.format(Locale.US, "%.1f", athlete.bestUpgradeDeltaKg)} kg (+${String.format(Locale.US, "%.0f", athlete.bestUpgradePercent)}%)"
                                                } else {
                                                    "Lifetime Trophies: ${athlete.lifetimeTrophies} • Streak ${athlete.streakDays}d"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.secondaryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    IronBadge(
                                        text = podiumMetricText(athlete, leaderboardMode),
                                        containerColor = if (idx == 0) colors.buttonBg else colors.surfaceElevated,
                                        contentColor = if (idx == 0) IronGold else colors.primaryText,
                                        borderColor = if (idx == 0) colors.buttonBg else colors.border
                                    )
                                }
                            }
                        }
                    }

                    // Light-Mode Personal Records & Achievement Badges Showcase (Pin up to 3 on Profile!)
                    item {
                        AchievementBadgesShowcaseSection(
                            badges = myAchievementBadges,
                            pinnedBadgeIds = profile.pinnedBadges,
                            onTogglePin = onTogglePinnedBadge
                        )
                    }

                    // Lifetime Trophy Archive Cabinet
                    item {
                        IronCard {
                            Text("Lifetime Trophy Archive", style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Total Lifetime Trophies: ${profile.lifetimeTrophies} • Past months archive automatically on the 1st.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.secondaryText
                            )
                            if (archives.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                archives.forEach { arch ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(arch.monthLabel, style = MaterialTheme.typography.bodyMedium, color = colors.primaryText)
                                        Text(
                                            text = "Rank #${arch.finalRank} • ${arch.trophies} trophies",
                                            fontFamily = IronMonoFont,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.goldDeep
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    // --- TAB 2: DIRECT MESSAGES & COMMUNITY GROUP CHATS ---
                    item {
                        Text("Community Group Chats", style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                    }
                    items(communityChannels, key = { it.id }) { ch ->
                        ChannelListCard(ch, isCommunity = true) { onSelectChannel(ch) }
                    }

                    item {
                        Text("Direct Messages", style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                    }
                    if (dmChannels.isEmpty()) {
                        item {
                            IronCard(containerColor = colors.surfaceElevated) {
                                Text(
                                    text = "No direct messages yet. Tap any athlete's profile or DM icon in the Feed to start a private chat.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.secondaryText
                                )
                            }
                        }
                    } else {
                        items(dmChannels, key = { it.id }) { ch ->
                            ChannelListCard(ch, isCommunity = false) { onSelectChannel(ch) }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    // Comments Sheet Dialog
    if (selectedPostForComments != null) {
        var commentInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { onOpenComments(null) },
            containerColor = colors.surface,
            title = { Text("Comments", style = MaterialTheme.typography.titleLarge, color = colors.primaryText) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (activeComments.isEmpty()) {
                        Text("No comments yet. Be the first to hype this lift!", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                    } else {
                        Column(
                            modifier = Modifier.height(200.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            activeComments.takeLast(8).forEach { c ->
                                Surface(
                                    color = colors.surfaceElevated,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(c.authorName, style = MaterialTheme.typography.labelLarge, color = colors.primaryText)
                                        Text(c.text, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                                    }
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = commentInput,
                        onValueChange = { commentInput = it.take(240) },
                        placeholder = { Text("Add a comment...") },
                        singleLine = true,
                        colors = ironTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (commentInput.isNotBlank()) {
                            onAddComment(selectedPostForComments, commentInput)
                            commentInput = ""
                        }
                    }
                ) {
                    Text("Send", color = colors.primaryText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { onOpenComments(null) }) {
                    Text("Close", color = colors.secondaryText)
                }
            }
        )
    }

    // New Lift Media (Photo or Video) / Transformation Post Dialog
    if (showNewPostDialog) {
        NewLiftMediaPostDialog(
            initialExerciseName = prefillExerciseName,
            initialLiftDelta = prefillLiftDelta,
            initialTitle = prefillTitle,
            initialCaption = prefillCaption,
            initialMediaUri = prefillMediaUri,
            onDismiss = { showNewPostDialog = false },
            onPublish = { title, body, uri, mediaType, exName, deltaKg ->
                onPublishMediaOrUpdate(title, body, uri, mediaType, exName, deltaKg)
                showNewPostDialog = false
            }
        )
    }

    // New Community Group Chat Dialog
    if (showNewGroupDialog) {
        var groupName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewGroupDialog = false },
            containerColor = colors.surface,
            title = { Text("Create Group Chat", style = MaterialTheme.typography.titleLarge, color = colors.primaryText) },
            text = {
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it.take(60) },
                    label = { Text("Group Name") },
                    placeholder = { Text("e.g. 5AM Powerlifting Crew") },
                    singleLine = true,
                    colors = ironTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (groupName.isNotBlank()) {
                            onCreateGroupChat(groupName)
                            showNewGroupDialog = false
                        }
                    }
                ) {
                    Text("Create", color = colors.primaryText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewGroupDialog = false }) {
                    Text("Cancel", color = colors.secondaryText)
                }
            }
        )
    }

    // TikTok-Style Athlete Profile Modal (with Custom Banner, @Handle, Edit Profile, Activity Heatmap & Up-to-3 Pinned Badges!)
    viewingProfile?.let { rawTarget ->
        val isMe = rawTarget.userId == currentUserId
        val targetAthlete = if (isMe) {
            rawTarget.copy(
                displayName = profile.displayName,
                handle = profile.handle,
                bio = profile.bio,
                bannerUri = profile.bannerUri,
                avatarUri = profile.avatarUri,
                pinnedBadges = profile.pinnedBadges
            )
        } else rawTarget
        val isFollowing = targetAthlete.userId in followingIds
        val athletePosts = posts.filter { it.authorId == targetAthlete.userId }
        TikTokAthleteProfileDialog(
            athlete = targetAthlete,
            isMe = isMe,
            isFollowing = isFollowing,
            athletePosts = athletePosts,
            myProfile = profile,
            myWorkoutLogs = workoutLogs,
            myBadges = myAchievementBadges,
            onTogglePinnedBadge = onTogglePinnedBadge,
            onUpdateIdentity = onUpdateIdentity,
            onToggleRestDay = onToggleRestDay,
            onSetHolidayMode = onSetHolidayMode,
            onToggleFollow = { onToggleFollow(targetAthlete, isFollowing) },
            onMessage = {
                viewingProfile = null
                arenaTab = 2
                onStartDm(targetAthlete)
            },
            onShareProfile = {
                val handleTxt = if (targetAthlete.handle.isNotBlank()) " (@${targetAthlete.handle})" else ""
                shareTextViaAndroidSheet(
                    context = context,
                    subject = "IRON Athlete — ${targetAthlete.displayName}$handleTxt",
                    body = "Follow ${targetAthlete.displayName}$handleTxt on IRON! ${formatWeightDelta(targetAthlete.totalLiftUpgradeKg, profile.unitSystem)} total lift upgrades • ${targetAthlete.monthlyTrophies} Monthly PR Trophies."
                )
            },
            onOpenNewPost = {
                viewingProfile = null
                prefillExerciseName = ""
                prefillLiftDelta = ""
                prefillTitle = ""
                prefillCaption = ""
                prefillMediaUri = null
                showNewPostDialog = true
            },
            onOpenMediaPost = { post -> viewingMediaPost = post },
            onCloneSplit = { post -> onCloneSplit(post) },
            onOpenExercise = { exName ->
                viewingProfile = null
                onOpenExerciseDetail(exName)
            },
            onDismiss = { viewingProfile = null }
        )
    }

    // Full-Screen TikTok-Style Vertical Photo & Video Viewer!
    viewingMediaPost?.let { post ->
        TikTokMediaViewerDialog(
            post = post,
            currentUserId = currentUserId,
            onToggleLike = { onToggleLike(post) },
            onOpenComments = { onOpenComments(post.id) },
            onShare = {
                onSharePost(post)
                shareTextViaAndroidSheet(
                    context = context,
                    subject = "IRON Lift — ${post.title}",
                    body = "${post.authorName} on IRON: ${post.title}\n${post.body}"
                )
            },
            onOpenAuthorProfile = {
                viewingMediaPost = null
                viewingProfile = resolveAthleteForUser(post.authorId, post.authorName)
            },
            onDismiss = { viewingMediaPost = null }
        )
    }
}

private fun podiumMetricText(athlete: AthleteProfile, leaderboardMode: Int): String {
    return if (leaderboardMode == 0) {
        "+${String.format(Locale.US, "%.1f", athlete.totalLiftUpgradeKg)} kg"
    } else {
        "${athlete.monthlyTrophies} PRs"
    }
}

@Composable
private fun NewLiftMediaPostDialog(
    initialExerciseName: String,
    initialLiftDelta: String,
    initialTitle: String = "",
    initialCaption: String = "",
    initialMediaUri: String? = null,
    onDismiss: () -> Unit,
    onPublish: (
        title: String,
        body: String,
        mediaUri: String?,
        mediaType: String,
        exerciseName: String?,
        liftDeltaKg: Double?
    ) -> Unit
) {
    val colors = LocalIronColors.current
    val context = LocalContext.current
    var title by remember {
        mutableStateOf(
            when {
                initialTitle.isNotBlank() -> initialTitle
                initialExerciseName.isNotBlank() -> "$initialExerciseName Lift Clip"
                else -> ""
            }
        )
    }
    var body by remember { mutableStateOf(initialCaption) }
    var exerciseTag by remember { mutableStateOf(initialExerciseName) }
    var deltaKgText by remember { mutableStateOf(initialLiftDelta) }
    var selectedUri by remember { mutableStateOf<Uri?>(initialMediaUri?.let { Uri.parse(it) }) }
    var selectedMediaType by remember { mutableStateOf(if (!initialMediaUri.isNullOrBlank()) "IMAGE" else "NONE") }

    // Zero-permission Android Photo & Video Picker!
    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val mime = context.contentResolver.getType(uri).orEmpty()
            selectedUri = uri
            selectedMediaType = if (mime.startsWith("video", ignoreCase = true)) "VIDEO" else "IMAGE"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Text("Post Lifting Video or Photo", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80) },
                    label = { Text("Headline") },
                    placeholder = { Text("e.g. 120kg Bench PR Clean Pause") },
                    singleLine = true,
                    colors = ironTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it.take(400) },
                    label = { Text("Caption / Lift Notes") },
                    placeholder = { Text("Share form notes, cues, or how the lift felt...") },
                    colors = ironTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = exerciseTag,
                        onValueChange = { exerciseTag = it.take(45) },
                        label = { Text("Lift Tag") },
                        placeholder = { Text("Bench Press") },
                        singleLine = true,
                        colors = ironTextFieldColors(),
                        modifier = Modifier.weight(1.3f)
                    )
                    OutlinedTextField(
                        value = deltaKgText,
                        onValueChange = { deltaKgText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                        label = { Text("+kg Gain") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = ironTextFieldColors(),
                        modifier = Modifier.weight(0.7f)
                    )
                }

                if (selectedUri != null && selectedMediaType == "IMAGE") {
                    AsyncImage(
                        model = selectedUri,
                        contentDescription = "Selected media preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                    )
                }

                IronSecondaryButton(
                    text = when {
                        selectedUri != null && selectedMediaType == "VIDEO" -> "Lifting Video Attached • Change"
                        selectedUri != null -> "Photo Attached • Change"
                        else -> "Attach Lift Video or Photo"
                    },
                    onClick = {
                        mediaPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (title.isNotBlank() && body.isNotBlank()) {
                        onPublish(
                            title.trim(),
                            body.trim(),
                            selectedUri?.toString(),
                            selectedMediaType,
                            exerciseTag.trim().ifBlank { null },
                            deltaKgText.toDoubleOrNull()
                        )
                    }
                }
            ) {
                Text("Publish", color = colors.primaryText, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.secondaryText)
            }
        }
    )
}

@Composable
private fun ArenaPostCard(
    post: ArenaPost,
    currentUserId: String,
    onOpenAuthorProfile: () -> Unit,
    onOpenMediaViewer: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onShare: () -> Unit,
    onCloneSplit: () -> Unit
) {
    val colors = LocalIronColors.current
    val isPr = post.postType == "PR_MILESTONE"
    val isSplit = post.postType == "WORKOUT_SPLIT" && post.splitExercises.isNotEmpty()
    val hasMedia = post.mediaUri.isNotBlank()
    val isVideo = post.mediaType.equals("VIDEO", ignoreCase = true)
    val liked = currentUserId in post.likedByUids

    IronCard(
        containerColor = if (isPr) colors.goldTint else colors.surface,
        borderColor = if (isPr) colors.goldBorder else colors.border
    ) {
        // Author row — clicking opens TikTok-style Athlete Profile!
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onOpenAuthorProfile),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                AthleteAvatarBadge(name = post.authorName, size = 38.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(post.authorName, style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                    Text(
                        text = when {
                            isPr -> "PR Trophy Milestone"
                            isSplit -> "Published Workout Split"
                            isVideo -> "Lifting Video • Tap profile"
                            hasMedia -> "Lifting Photo • Tap profile"
                            else -> "Arena Update"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText
                    )
                }
            }
            if (isPr && post.trophiesAwarded > 0) {
                IronBadge(
                    text = "+${post.trophiesAwarded} PR",
                    containerColor = colors.buttonBg,
                    contentColor = IronGold,
                    borderColor = colors.buttonBg
                )
            } else if (post.liftDeltaKg > 0.0) {
                IronBadge(
                    text = "+${String.format(Locale.US, "%.1f", post.liftDeltaKg)} kg",
                    containerColor = colors.goldTint,
                    contentColor = colors.goldDeep,
                    borderColor = colors.goldBorder
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(post.title, style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
        Spacer(modifier = Modifier.height(4.dp))
        Text(post.body, style = MaterialTheme.typography.bodyMedium, color = colors.secondaryText)

        // Photo or Video Media Card (Tap opens TikTok-style Full-Screen Vertical Viewer!)
        if (hasMedia) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(IronJetBlack)
                    .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenMediaViewer)
            ) {
                if (!isVideo) {
                    AsyncImage(
                        model = Uri.parse(post.mediaUri),
                        contentDescription = post.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(listOf(Color(0xFF141418), Color(0xFF0A0A0C)))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(IronWhite.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                IronIcon(IronIconType.PLAY, "Play lifting video", size = 24.dp, tint = IronWhite)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Tap to Watch Lift Reel",
                                style = MaterialTheme.typography.labelLarge,
                                color = IronWhite
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = IronJetBlack.copy(alpha = 0.8f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Text(
                        text = if (isVideo) "LIFT VIDEO" else "LIFT PHOTO",
                        fontFamily = IronMonoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = IronWhite,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        if (isSplit) {
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                color = colors.surfaceElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    post.splitExercises.take(4).forEachIndexed { idx, ex ->
                        val name = ex["name"] as? String ?: "Exercise"
                        val sets = (ex["sets"] as? Number)?.toInt() ?: 4
                        val reps = (ex["reps"] as? Number)?.toInt() ?: 8
                        Text(
                            text = "${idx + 1}. $name • ${sets}×$reps",
                            fontFamily = IronMonoFont,
                            fontSize = 12.sp,
                            color = colors.primaryText
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            IronPrimaryButton(
                text = "Copy to My Plan",
                onClick = onCloneSplit,
                testTag = "copy_split_button_${post.id}"
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = colors.border)
        Spacer(modifier = Modifier.height(8.dp))

        // Full Social Action Bar: Like, Comment, Share!
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable(onClick = onToggleLike)
                        .padding(vertical = 4.dp)
                        .testTag("like_post_${post.id}")
                ) {
                    IronIcon(
                        type = if (liked) IronIconType.HEART_FILLED else IronIconType.HEART,
                        contentDescription = "Like",
                        tint = if (liked) IronGold else colors.secondaryText,
                        size = 18.dp,
                        filled = liked
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("${post.likesCount}", fontFamily = IronMonoFont, fontSize = 12.sp, color = colors.primaryText)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable(onClick = onOpenComments)
                        .padding(vertical = 4.dp)
                        .testTag("comment_post_${post.id}")
                ) {
                    IronIcon(IronIconType.COMMENT, "Comment", tint = colors.secondaryText, size = 18.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("${post.commentsCount}", fontFamily = IronMonoFont, fontSize = 12.sp, color = colors.primaryText)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable(onClick = onShare)
                        .padding(vertical = 4.dp)
                        .testTag("share_post_${post.id}")
                ) {
                    IronIcon(IronIconType.SHARE, "Share", tint = colors.secondaryText, size = 18.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("${post.sharesCount}", fontFamily = IronMonoFont, fontSize = 12.sp, color = colors.primaryText)
                }
            }

            if (post.exerciseName.isNotBlank()) {
                IronBadge(text = post.exerciseName)
            }
        }
    }
}

/**
 * TikTok-Style Athlete Profile Modal:
 * Avatar, bio, Following / Followers / Likes / Lift Upgrades stats, Follow / Message / Share Profile actions,
 * and 3-tab content grid (9:16 Lifting Media Grid, Published Splits, Upgraded Lifts).
 */
@Composable
fun TikTokAthleteProfileDialog(
    athlete: AthleteProfile,
    isMe: Boolean,
    isFollowing: Boolean,
    athletePosts: List<ArenaPost>,
    myProfile: UserProfile,
    myWorkoutLogs: List<WorkoutLog> = emptyList(),
    myBadges: List<IronAchievementBadge> = emptyList(),
    onTogglePinnedBadge: (String) -> Unit = {},
    onUpdateIdentity: (displayName: String, handle: String, bio: String, bannerUri: String, avatarUri: String) -> Unit = { _, _, _, _, _ -> },
    onToggleRestDay: (Int) -> Unit = {},
    onSetHolidayMode: (Boolean, Int) -> Unit = { _, _ -> },
    onToggleFollow: () -> Unit,
    onMessage: () -> Unit,
    onShareProfile: () -> Unit,
    onOpenNewPost: () -> Unit,
    onOpenMediaPost: (ArenaPost) -> Unit,
    onCloneSplit: (ArenaPost) -> Unit,
    onOpenExercise: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalIronColors.current
    var profileTab by remember { mutableIntStateOf(0) } // 0 = Media, 1 = Badges, 2 = Splits, 3 = Upgrades
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showStreakDialog by remember { mutableStateOf(false) }
    val handle = "@" + athlete.handle.ifBlank {
        sanitizeAthleteHandle(athlete.displayName)
    }
    val totalLikes = athletePosts.sumOf { it.likesCount }.coerceAtLeast(athlete.totalLikesCount)
    val mediaPosts = athletePosts.filter { it.mediaUri.isNotBlank() || it.postType == "PR_MILESTONE" }
    val splitPosts = athletePosts.filter { it.postType == "WORKOUT_SPLIT" && it.splitExercises.isNotEmpty() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .statusBarsPadding()
                .navigationBarsPadding(),
            color = colors.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top TikTok Profile Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss, modifier = Modifier.size(44.dp)) {
                        IronIcon(IronIconType.BACK, "Back", size = 20.dp, tint = colors.primaryText)
                    }
                    Text(athlete.displayName, style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isMe) {
                            IconButton(
                                onClick = { showEditProfileDialog = true },
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("profile_edit_icon_button")
                            ) {
                                IronIcon(IronIconType.EDIT, "Edit profile", size = 19.dp, tint = colors.primaryText)
                            }
                        }
                        IconButton(onClick = onShareProfile, modifier = Modifier.size(44.dp)) {
                            IronIcon(IronIconType.SHARE, "Share profile", size = 20.dp, tint = colors.primaryText)
                        }
                    }
                }
                HorizontalDivider(color = colors.border)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Custom Profile Banner + Overlapping Circular Avatar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(172.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(126.dp)
                                .background(
                                    Brush.horizontalGradient(listOf(Color(0xFF111111), Color(0xFF232329), Color(0xFF111111)))
                                )
                                .clickable(enabled = isMe) { showEditProfileDialog = true },
                            contentAlignment = Alignment.Center
                        ) {
                            if (athlete.bannerUri.isNotBlank()) {
                                AsyncImage(
                                    model = Uri.parse(athlete.bannerUri),
                                    contentDescription = "Athlete Profile Banner",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    IronAnvilEmblem(size = 34.dp, inverted = true)
                                    if (isMe) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Tap to Add Banner",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = IronWhite.copy(alpha = 0.72f)
                                        )
                                    }
                                }
                            }
                        }

                        // Overlapping Avatar anchored at bottom center
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .size(92.dp)
                                .clip(CircleShape)
                                .background(colors.background)
                                .padding(4.dp)
                                .clickable(enabled = isMe) { showEditProfileDialog = true },
                            contentAlignment = Alignment.Center
                        ) {
                            if (athlete.avatarUri.isNotBlank()) {
                                AsyncImage(
                                    model = Uri.parse(athlete.avatarUri),
                                    contentDescription = "${athlete.displayName} Avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .border(1.5.dp, colors.border, CircleShape)
                                )
                            } else {
                                AthleteAvatarBadge(name = athlete.displayName, size = 84.dp)
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = athlete.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = colors.primaryText
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(handle, fontFamily = IronMonoFont, fontSize = 13.sp, color = colors.secondaryText)
                        if (athlete.bio.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = athlete.bio,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.primaryText,
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // TikTok-style 4-metric row: Following | Followers | Likes | Lift Gains
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ProfileStatCell("${athlete.followingCount}", "Following")
                            ProfileStatCell("${athlete.followersCount}", "Followers")
                            ProfileStatCell("$totalLikes", "Likes")
                            ProfileStatCell(
                                formatWeightDelta(athlete.totalLiftUpgradeKg, myProfile.unitSystem),
                                "Upgrades",
                                highlightGold = athlete.totalLiftUpgradeKg > 0.0
                            )
                        }

                    // Up to 3 Pinned Badges Showcase Strip on Profile!
                    if (athlete.pinnedBadges.isNotEmpty() || isMe) {
                        Spacer(modifier = Modifier.height(14.dp))
                        if (athlete.pinnedBadges.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = colors.surfaceElevated,
                                border = BorderStroke(1.dp, colors.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { profileTab = 1 }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    IronIcon(IronIconType.STAR_PR, "Pin badges", size = 15.dp, tint = IronGold, filled = true)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Pin up to 3 achievement badges to showcase here",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.secondaryText
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                athlete.pinnedBadges.take(3).forEach { badgeId ->
                                    val meta = myBadges.firstOrNull { it.id == badgeId }
                                    val (fallbackLabel, fallbackKind) = badgeDisplayLabel(badgeId)
                                    val iconKind = meta?.iconKind ?: fallbackKind
                                    val chipLabel = meta?.shortChipLabel ?: fallbackLabel
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = colors.surface,
                                        border = BorderStroke(1.dp, colors.goldBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { if (isMe) profileTab = 1 }
                                            .testTag("profile_pinned_badge_$badgeId")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            AchievementBadgeArtwork(kind = iconKind, unlocked = true, size = 28.dp)
                                            Text(
                                                text = chipLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.primaryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Action Buttons Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isMe) {
                            IronPrimaryButton(
                                text = "Edit Profile",
                                onClick = { showEditProfileDialog = true },
                                modifier = Modifier.weight(1f),
                                testTag = "profile_edit_button"
                            )
                            IronSecondaryButton(
                                text = "Post Lift",
                                onClick = onOpenNewPost,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            if (isFollowing) {
                                IronSecondaryButton(
                                    text = "Following",
                                    onClick = onToggleFollow,
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                IronPrimaryButton(
                                    text = "Follow",
                                    onClick = onToggleFollow,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            IronSecondaryButton(
                                text = "Message",
                                onClick = onMessage,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (isMe) {
                        Spacer(modifier = Modifier.height(14.dp))
                        WorkoutActivityHeatmapCard(
                            workoutLogs = myWorkoutLogs,
                            profile = myProfile,
                            onOpenStreakSettings = { showStreakDialog = true }
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    IronSegmentedControl(
                        options = listOf(
                            "Media",
                            "Badges",
                            "Splits",
                            "Upgrades"
                        ),
                        selectedIndex = profileTab,
                        onSelect = { profileTab = it }
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    when (profileTab) {
                        0 -> {
                            // 3-column TikTok 9:16 vertical lifting media grid!
                            if (mediaPosts.isEmpty()) {
                                IronCard(containerColor = colors.surfaceElevated) {
                                    Text(
                                        text = if (isMe) "Post your first lifting video or photo clip to build your IRON media reel!" else "No lifting clips posted yet.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.secondaryText,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            } else {
                                val rows = mediaPosts.chunked(3)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    rows.forEach { rowPosts ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            rowPosts.forEach { post ->
                                                TikTokGridTile(
                                                    post = post,
                                                    onClick = { onOpenMediaPost(post) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            repeat(3 - rowPosts.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            // Light-Mode Achievement Badges Showcase (Pin up to 3 if viewing own profile!)
                            if (isMe) {
                                AchievementBadgesShowcaseSection(
                                    badges = myBadges,
                                    pinnedBadgeIds = athlete.pinnedBadges,
                                    onTogglePin = onTogglePinnedBadge
                                )
                            } else if (athlete.pinnedBadges.isEmpty()) {
                                IronCard(containerColor = colors.surfaceElevated) {
                                    Text(
                                        text = "${athlete.displayName} has not pinned any achievement badges yet.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.secondaryText,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    athlete.pinnedBadges.take(3).forEach { badgeId ->
                                        val (label, iconKind) = badgeDisplayLabel(badgeId)
                                        IronCard(containerColor = colors.surface, borderColor = colors.goldBorder) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                AchievementBadgeArtwork(kind = iconKind, unlocked = true, size = 40.dp)
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column {
                                                    Text(label, style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                                                    Text("Pinned Showcase Badge", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            if (splitPosts.isEmpty()) {
                                IronCard(containerColor = colors.surfaceElevated) {
                                    Text("No published workout splits yet.", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    splitPosts.forEach { sp ->
                                        IronCard {
                                            Text(sp.splitTitle.ifBlank { sp.title }, style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(sp.body, style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                                            Spacer(modifier = Modifier.height(10.dp))
                                            IronPrimaryButton("Copy to My Plan", { onCloneSplit(sp) })
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            if (athlete.exerciseUpgrades.isEmpty()) {
                                IronCard(containerColor = colors.surfaceElevated) {
                                    Text("No upgraded lifts recorded yet.", style = MaterialTheme.typography.bodySmall, color = colors.secondaryText)
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    athlete.exerciseUpgrades.entries.sortedByDescending { it.value }.forEach { (key, gainKg) ->
                                        val prettyName = key.split("_").joinToString(" ") { w ->
                                            w.replaceFirstChar { it.uppercaseChar() }
                                        }
                                        IronCard(
                                            onClick = { onOpenExercise(prettyName) },
                                            contentPadding = PaddingValues(12.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    IronIcon(IronIconType.TREND_UP, "Lift gain", size = 16.dp, tint = IronGold)
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(prettyName, style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                                                }
                                                IronBadge(
                                                    text = formatWeightDelta(gainKg, myProfile.unitSystem),
                                                    containerColor = colors.goldTint,
                                                    contentColor = colors.goldDeep,
                                                    borderColor = colors.goldBorder
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }

    if (showEditProfileDialog && isMe) {
        EditProfileDialog(
            initialDisplayName = athlete.displayName,
            initialHandle = athlete.handle.ifBlank { sanitizeAthleteHandle(athlete.displayName) },
            initialBio = athlete.bio,
            initialBannerUri = athlete.bannerUri,
            initialAvatarUri = athlete.avatarUri,
            onDismiss = { showEditProfileDialog = false },
            onSave = { name, newHandle, bio, bannerUri, avatarUri ->
                onUpdateIdentity(name, newHandle, bio, bannerUri, avatarUri)
                showEditProfileDialog = false
            }
        )
    }

    if (showStreakDialog && isMe) {
        StreakProtectionDialog(
            profile = myProfile,
            onToggleRestDay = onToggleRestDay,
            onSetHolidayMode = onSetHolidayMode,
            onDismiss = { showStreakDialog = false }
        )
    }
}

@Composable
private fun EditProfileDialog(
    initialDisplayName: String,
    initialHandle: String,
    initialBio: String,
    initialBannerUri: String,
    initialAvatarUri: String,
    onDismiss: () -> Unit,
    onSave: (displayName: String, handle: String, bio: String, bannerUri: String, avatarUri: String) -> Unit
) {
    val colors = LocalIronColors.current
    val context = LocalContext.current
    var displayName by remember { mutableStateOf(initialDisplayName) }
    var handleInput by remember { mutableStateOf(initialHandle) }
    var bioInput by remember { mutableStateOf(initialBio) }
    var bannerUri by remember { mutableStateOf(initialBannerUri) }
    var avatarUri by remember { mutableStateOf(initialAvatarUri) }

    // Zero-permission Android Photo Picker for Banner & Avatar
    val bannerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            bannerUri = uri.toString()
        }
    }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            avatarUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Text("Edit Athlete Profile", style = MaterialTheme.typography.titleLarge, color = colors.primaryText)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Banner preview & picker
                Text("Profile Banner", style = MaterialTheme.typography.labelMedium, color = colors.secondaryText)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(86.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFF111111), Color(0xFF26262E))))
                        .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                        .clickable {
                            bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        .testTag("edit_profile_banner_picker"),
                    contentAlignment = Alignment.Center
                ) {
                    if (bannerUri.isNotBlank()) {
                        AsyncImage(
                            model = Uri.parse(bannerUri),
                            contentDescription = "Selected Profile Banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IronAnvilEmblem(size = 24.dp, inverted = true)
                            Spacer(Modifier.height(4.dp))
                            Text("Tap to Pick Banner Photo", style = MaterialTheme.typography.labelSmall, color = IronWhite)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IronSecondaryButton(
                        text = if (bannerUri.isBlank()) "Add Banner" else "Change Banner",
                        onClick = {
                            bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f)
                    )
                    if (bannerUri.isNotBlank()) {
                        IronSecondaryButton(
                            text = "Remove",
                            onClick = { bannerUri = "" },
                            modifier = Modifier.weight(0.6f)
                        )
                    }
                }

                // Avatar preview & picker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, colors.border, CircleShape)
                            .clickable {
                                avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                            .testTag("edit_profile_avatar_picker"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (avatarUri.isNotBlank()) {
                            AsyncImage(
                                model = Uri.parse(avatarUri),
                                contentDescription = "Selected Avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            AthleteAvatarBadge(name = displayName.ifBlank { "IRON" }, size = 56.dp)
                        }
                    }
                    IronSecondaryButton(
                        text = if (avatarUri.isBlank()) "Choose Profile Photo" else "Change Profile Photo",
                        onClick = {
                            avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it.take(40) },
                    label = { Text("Display Name") },
                    singleLine = true,
                    colors = ironTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_name_input")
                )

                OutlinedTextField(
                    value = handleInput,
                    onValueChange = { raw ->
                        handleInput = raw.lowercase(Locale.US).filter { it.isLetterOrDigit() || it == '_' || it == '.' }.take(24)
                    },
                    label = { Text("Username (@handle)") },
                    prefix = { Text("@", fontFamily = IronMonoFont, color = colors.secondaryText) },
                    singleLine = true,
                    colors = ironTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_handle_input")
                )

                OutlinedTextField(
                    value = bioInput,
                    onValueChange = { bioInput = it.take(160) },
                    label = { Text("Bio") },
                    placeholder = { Text("Powerbuilding • Push/Pull/Legs • Chasing 140kg Bench") },
                    minLines = 2,
                    maxLines = 4,
                    colors = ironTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_bio_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cleanName = displayName.trim().ifBlank { initialDisplayName }
                    val cleanHandle = sanitizeAthleteHandle(handleInput.ifBlank { cleanName })
                    onSave(cleanName, cleanHandle, bioInput.trim(), bannerUri, avatarUri)
                },
                modifier = Modifier.testTag("edit_profile_save_button")
            ) {
                Text("Save Profile", color = colors.primaryText, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.secondaryText)
            }
        }
    )
}

@Composable
private fun ProfileStatCell(value: String, label: String, highlightGold: Boolean = false) {
    val colors = LocalIronColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = IronMonoFont,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = if (highlightGold) IronGold else colors.primaryText
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.secondaryText)
    }
}

@Composable
private fun TikTokGridTile(
    post: ArenaPost,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalIronColors.current
    val isVideo = post.mediaType.equals("VIDEO", ignoreCase = true)
    Box(
        modifier = modifier
            .aspectRatio(0.66f)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF141418))
            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        if (post.mediaUri.isNotBlank() && !isVideo) {
            AsyncImage(
                model = Uri.parse(post.mediaUri),
                contentDescription = post.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                IronIcon(
                    type = if (isVideo) IronIconType.PLAY else IronIconType.TROPHY,
                    contentDescription = post.title,
                    size = 24.dp,
                    tint = if (isVideo) IronWhite else IronGold,
                    filled = !isVideo
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = post.exerciseName.ifBlank { post.title },
                    style = MaterialTheme.typography.labelSmall,
                    color = IronWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
        // Bottom-left like counter badge like TikTok
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IronIcon(IronIconType.HEART_FILLED, "Likes", size = 12.dp, tint = IronWhite, filled = true)
            Spacer(modifier = Modifier.width(3.dp))
            Text("${post.likesCount}", fontFamily = IronMonoFont, fontSize = 10.sp, color = IronWhite)
        }
    }
}

/**
 * Full-Screen TikTok-Style Vertical Photo & Video Viewer with looping VideoView + vertical Like/Comment/Share rail.
 */
@Composable
private fun TikTokMediaViewerDialog(
    post: ArenaPost,
    currentUserId: String,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onShare: () -> Unit,
    onOpenAuthorProfile: () -> Unit,
    onDismiss: () -> Unit
) {
    val isVideo = post.mediaType.equals("VIDEO", ignoreCase = true)
    val liked = currentUserId in post.likedByUids

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Center Media Canvas (VideoView for videos, AsyncImage for photos, Gold Trophy Card for PRs)
            if (post.mediaUri.isNotBlank() && isVideo) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            setVideoURI(Uri.parse(post.mediaUri))
                            setOnPreparedListener { mp ->
                                mp.isLooping = true
                                start()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else if (post.mediaUri.isNotBlank()) {
                AsyncImage(
                    model = Uri.parse(post.mediaUri),
                    contentDescription = post.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    IronGoldTrophyArtwork(size = 120.dp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(post.title, style = MaterialTheme.typography.headlineSmall, color = IronGold, textAlign = TextAlign.Center)
                }
            }

            // Close button top-left
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
            ) {
                IronIcon(IronIconType.CLOSE, "Close viewer", size = 20.dp, tint = IronWhite)
            }

            // TikTok Right-Side Vertical Action Rail (Like, Comment, Share)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable(onClick = onOpenAuthorProfile)
                ) {
                    AthleteAvatarBadge(name = post.authorName, size = 44.dp)
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable(onClick = onToggleLike)
                ) {
                    IronIcon(
                        type = if (liked) IronIconType.HEART_FILLED else IronIconType.HEART,
                        contentDescription = "Like",
                        size = 28.dp,
                        tint = if (liked) IronGold else IronWhite,
                        filled = liked
                    )
                    Text("${post.likesCount}", fontFamily = IronMonoFont, fontSize = 12.sp, color = IronWhite)
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable(onClick = onOpenComments)
                ) {
                    IronIcon(IronIconType.COMMENT, "Comment", size = 26.dp, tint = IronWhite)
                    Text("${post.commentsCount}", fontFamily = IronMonoFont, fontSize = 12.sp, color = IronWhite)
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable(onClick = onShare)
                ) {
                    IronIcon(IronIconType.SHARE, "Share", size = 26.dp, tint = IronWhite)
                    Text("${post.sharesCount}", fontFamily = IronMonoFont, fontSize = 12.sp, color = IronWhite)
                }
            }

            // Bottom-left caption overlay
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 18.dp, end = 86.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "@${post.authorName.lowercase(Locale.US).replace(" ", "")}",
                    fontFamily = IronMonoFont,
                    fontWeight = FontWeight.Bold,
                    color = IronWhite,
                    modifier = Modifier.clickable(onClick = onOpenAuthorProfile)
                )
                Text(post.title, style = MaterialTheme.typography.titleMedium, color = IronWhite)
                Text(post.body, style = MaterialTheme.typography.bodySmall, color = IronWhite.copy(alpha = 0.85f), maxLines = 3)
            }
        }
    }
}

@Composable
private fun PodiumColumn(
    athlete: AthleteProfile,
    rank: Int,
    metricLabel: String,
    metal: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isFirst: Boolean = false
) {
    val colors = LocalIronColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        IronGoldTrophyArtwork(
            size = if (isFirst) 68.dp else 52.dp,
            primaryMetal = metal,
            highlightMetal = metal.copy(alpha = 0.72f),
            deepMetal = metal
        )
        Text(
            text = athlete.displayName.substringBefore(" "),
            style = MaterialTheme.typography.titleSmall,
            color = colors.primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "#$rank • $metricLabel",
            fontFamily = IronMonoFont,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (isFirst) colors.goldDeep else colors.secondaryText
        )
    }
}

@Composable
private fun ChannelListCard(
    channel: ChatChannel,
    isCommunity: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalIronColors.current
    IronCard(onClick = onClick, contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(if (isCommunity) colors.buttonBg else colors.surfaceElevated)
                        .border(1.dp, colors.border, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    IronIcon(
                        type = if (isCommunity) IronIconType.GROUP else IronIconType.DM,
                        contentDescription = channel.name,
                        tint = if (isCommunity) colors.buttonFg else colors.primaryText,
                        size = 19.dp
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(channel.name, style = MaterialTheme.typography.titleSmall, color = colors.primaryText)
                    Text(
                        text = channel.lastMessage.ifBlank { "Tap to open chat" },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IronBadge(text = if (isCommunity) "Group" else "DM")
        }
    }
}

@Composable
private fun ActiveChatRoomView(
    currentUserId: String,
    channel: ChatChannel,
    messages: List<ChatMessage>,
    onBack: () -> Unit,
    onSend: (String) -> Unit
) {
    val colors = LocalIronColors.current
    BackHandler { onBack() }
    var draft by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Surface(color = colors.surface, shadowElevation = 0.dp) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        IronIcon(IronIconType.BACK, "Back to Arena", size = 20.dp, tint = colors.primaryText)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Text(channel.name, style = MaterialTheme.typography.titleMedium, color = colors.primaryText)
                        Text(
                            text = if (channel.publicChannel) "Community Group Chat" else "Direct Message",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.secondaryText
                        )
                    }
                }
                HorizontalDivider(color = colors.border)
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Text(
                        text = "Start the conversation with a training check-in or lift clip!",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.secondaryText,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    val isMine = msg.senderId == currentUserId
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isMine) colors.buttonBg else colors.surfaceElevated,
                            border = if (isMine) null else BorderStroke(1.dp, colors.border),
                            modifier = Modifier.widthIn(max = 290.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                if (!isMine) {
                                    Text(
                                        text = msg.senderName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.secondaryText
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                }
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isMine) colors.buttonFg else colors.primaryText
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = colors.border)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it.take(400) },
                placeholder = { Text("Type a message...") },
                singleLine = true,
                colors = ironTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_message_input")
            )
            Surface(
                shape = CircleShape,
                color = colors.buttonBg,
                modifier = Modifier
                    .size(48.dp)
                    .clickable {
                        if (draft.isNotBlank()) {
                            onSend(draft)
                            draft = ""
                        }
                    }
                    .testTag("chat_send_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    IronIcon(IronIconType.SEND, "Send", tint = colors.buttonFg, size = 18.dp)
                }
            }
        }
    }
}

/**
 * Light-Mode Editorial Personal Records & Achievement Badges Showcase (explicitly crisp stark white
 * cards in Light Mode matching `image_be68634f.png`, dark-mode aware via LocalIronColors).
 * Allows pinning up to 3 badges to the athlete's TikTok-style profile!
 */
@Composable
fun AchievementBadgesShowcaseSection(
    badges: List<IronAchievementBadge>,
    pinnedBadgeIds: List<String>,
    onTogglePin: (String) -> Unit
) {
    val colors = LocalIronColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Personal Records & Badges",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.primaryText
                )
                Text(
                    text = "Pin up to 3 badges to display on your IRON profile",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondaryText
                )
            }
            IronBadge(
                text = "${pinnedBadgeIds.size}/3 Pinned",
                containerColor = colors.goldTint,
                contentColor = colors.goldDeep,
                borderColor = colors.goldBorder
            )
        }

        val rows = badges.chunked(2)
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { badge ->
                    val isPinned = badge.id in pinnedBadgeIds
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surface,
                        border = BorderStroke(
                            width = if (isPinned) 1.5.dp else 1.dp,
                            color = if (isPinned) IronGold else colors.border
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onTogglePin(badge.id) }
                            .testTag("badge_card_${badge.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (badge.unlocked) colors.goldTint else colors.surfaceElevated)
                                    .border(
                                        1.dp,
                                        if (badge.unlocked) colors.goldBorder else colors.border,
                                        RoundedCornerShape(14.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                AchievementBadgeArtwork(
                                    kind = badge.iconKind,
                                    unlocked = badge.unlocked,
                                    size = 38.dp
                                )
                            }

                            Text(
                                text = badge.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.primaryText,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = badge.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (badge.unlocked) colors.goldDeep else colors.secondaryText,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = badge.detailLine,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondaryText,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isPinned) colors.buttonBg else colors.surfaceElevated,
                                border = BorderStroke(1.dp, if (isPinned) colors.buttonBg else colors.border)
                            ) {
                                Text(
                                    text = if (isPinned) "Pinned on Profile" else "+ Pin to Profile",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isPinned) colors.buttonFg else colors.primaryText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * Bespoke Canvas-drawn metallic gold & monochrome achievement emblems (zero stock emojis!).
 */
@Composable
fun AchievementBadgeArtwork(
    kind: BadgeIconKind,
    unlocked: Boolean,
    size: Dp = 36.dp
) {
    val colors = LocalIronColors.current
    val goldMain = if (unlocked) IronGold else colors.secondaryText.copy(alpha = 0.45f)
    val goldDeep = if (unlocked) IronGoldDeep else colors.secondaryText.copy(alpha = 0.35f)
    val goldHi = if (unlocked) IronGoldLight else colors.secondaryText.copy(alpha = 0.6f)
    val darkInk = if (unlocked) colors.primaryText else colors.secondaryText.copy(alpha = 0.45f)

    when (kind) {
        BadgeIconKind.TROPHY -> {
            IronGoldTrophyArtwork(
                size = size,
                primaryMetal = goldMain,
                highlightMetal = goldHi,
                deepMetal = goldDeep
            )
        }

        BadgeIconKind.FLAME -> {
            Canvas(modifier = Modifier.size(size)) {
                val w = this.size.width
                val h = this.size.height
                val outerFlame = Path().apply {
                    moveTo(w * 0.50f, h * 0.08f)
                    cubicTo(w * 0.72f, h * 0.28f, w * 0.84f, h * 0.48f, w * 0.80f, h * 0.70f)
                    cubicTo(w * 0.77f, h * 0.86f, w * 0.64f, h * 0.93f, w * 0.50f, h * 0.93f)
                    cubicTo(w * 0.34f, h * 0.93f, w * 0.21f, h * 0.84f, w * 0.20f, h * 0.67f)
                    cubicTo(w * 0.19f, h * 0.52f, w * 0.27f, h * 0.40f, w * 0.36f, h * 0.32f)
                    cubicTo(w * 0.34f, h * 0.42f, w * 0.40f, h * 0.46f, w * 0.42f, h * 0.36f)
                    cubicTo(w * 0.45f, h * 0.24f, w * 0.46f, h * 0.15f, w * 0.50f, h * 0.08f)
                    close()
                }
                drawPath(
                    outerFlame,
                    Brush.verticalGradient(listOf(goldHi, goldMain, goldDeep))
                )
                val innerCore = Path().apply {
                    moveTo(w * 0.50f, h * 0.46f)
                    cubicTo(w * 0.62f, h * 0.58f, w * 0.64f, h * 0.78f, w * 0.50f, h * 0.83f)
                    cubicTo(w * 0.36f, h * 0.78f, w * 0.38f, h * 0.58f, w * 0.50f, h * 0.46f)
                    close()
                }
                drawPath(innerCore, colors.surface.copy(alpha = 0.72f))
            }
        }

        BadgeIconKind.MEDAL -> {
            Canvas(modifier = Modifier.size(size)) {
                val w = this.size.width
                val h = this.size.height
                // Twin ribbons
                val leftRibbon = Path().apply {
                    moveTo(w * 0.30f, h * 0.10f)
                    lineTo(w * 0.44f, h * 0.10f)
                    lineTo(w * 0.50f, h * 0.38f)
                    lineTo(w * 0.36f, h * 0.38f)
                    close()
                }
                val rightRibbon = Path().apply {
                    moveTo(w * 0.70f, h * 0.10f)
                    lineTo(w * 0.56f, h * 0.10f)
                    lineTo(w * 0.50f, h * 0.38f)
                    lineTo(w * 0.64f, h * 0.38f)
                    close()
                }
                drawPath(leftRibbon, darkInk)
                drawPath(rightRibbon, darkInk.copy(alpha = 0.78f))
                // Metallic medal disc
                val cx = w * 0.50f
                val cy = h * 0.62f
                val r = w * 0.29f
                drawCircle(
                    brush = Brush.linearGradient(listOf(goldHi, goldMain, goldDeep)),
                    radius = r,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = goldDeep,
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = w * 0.04f)
                )
                // Crisp 5-point center star
                val star = Path().apply {
                    val outerR = r * 0.56f
                    val innerR = r * 0.25f
                    for (i in 0 until 10) {
                        val angle = -PI / 2.0 + i * PI / 5.0
                        val rad = if (i % 2 == 0) outerR else innerR
                        val sx = cx + (cos(angle) * rad).toFloat()
                        val sy = cy + (sin(angle) * rad).toFloat()
                        if (i == 0) moveTo(sx, sy) else lineTo(sx, sy)
                    }
                    close()
                }
                drawPath(star, colors.surface)
            }
        }

        BadgeIconKind.CROWN_BARBELL -> {
            Canvas(modifier = Modifier.size(size)) {
                val w = this.size.width
                val h = this.size.height
                // Gold crown on top
                val crown = Path().apply {
                    moveTo(w * 0.24f, h * 0.48f)
                    lineTo(w * 0.20f, h * 0.22f)
                    lineTo(w * 0.38f, h * 0.34f)
                    lineTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.62f, h * 0.34f)
                    lineTo(w * 0.80f, h * 0.22f)
                    lineTo(w * 0.76f, h * 0.48f)
                    close()
                }
                drawPath(crown, Brush.verticalGradient(listOf(goldHi, goldMain, goldDeep)))
                // Precision monochrome barbell underneath
                val barY = h * 0.70f
                drawLine(darkInk, Offset(w * 0.12f, barY), Offset(w * 0.88f, barY), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
                drawRoundRect(darkInk, Offset(w * 0.16f, h * 0.56f), Size(w * 0.11f, h * 0.28f), CornerRadius(w * 0.03f))
                drawRoundRect(darkInk, Offset(w * 0.73f, h * 0.56f), Size(w * 0.11f, h * 0.28f), CornerRadius(w * 0.03f))
            }
        }

        BadgeIconKind.STAR_PR -> {
            Canvas(modifier = Modifier.size(size)) {
                val w = this.size.width
                val h = this.size.height
                val cx = w / 2f
                val cy = h / 2f
                val star = Path().apply {
                    val outerR = w * 0.42f
                    val innerR = w * 0.19f
                    for (i in 0 until 10) {
                        val angle = -PI / 2.0 + i * PI / 5.0
                        val rad = if (i % 2 == 0) outerR else innerR
                        val sx = cx + (cos(angle) * rad).toFloat()
                        val sy = cy + (sin(angle) * rad).toFloat()
                        if (i == 0) moveTo(sx, sy) else lineTo(sx, sy)
                    }
                    close()
                }
                drawPath(star, Brush.linearGradient(listOf(goldHi, goldMain, goldDeep)))
                drawPath(star, goldDeep, style = Stroke(width = w * 0.035f, join = StrokeJoin.Round))
            }
        }

        BadgeIconKind.TREND_UP -> {
            Canvas(modifier = Modifier.size(size)) {
                val w = this.size.width
                val h = this.size.height
                val stroke = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val trend = Path().apply {
                    moveTo(w * 0.14f, h * 0.76f)
                    lineTo(w * 0.38f, h * 0.52f)
                    lineTo(w * 0.54f, h * 0.64f)
                    lineTo(w * 0.84f, h * 0.24f)
                }
                drawPath(trend, goldMain, style = stroke)
                val arrow = Path().apply {
                    moveTo(w * 0.62f, h * 0.24f)
                    lineTo(w * 0.84f, h * 0.24f)
                    lineTo(w * 0.84f, h * 0.46f)
                }
                drawPath(arrow, goldMain, style = stroke)
            }
        }
    }
}
