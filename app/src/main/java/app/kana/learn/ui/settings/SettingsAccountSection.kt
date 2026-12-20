package app.kana.learn.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import app.kana.learn.sync.CloudSyncUiState
import app.kana.learn.sync.SyncStatus
import app.kana.learn.ui.theme.KanaAlphas
import app.kana.learn.ui.components.AdaptiveAccessibilityRow
import app.kana.learn.ui.components.InsetGroupedIconBadge
import app.kana.learn.ui.components.InsetGroupedRow
import app.kana.learn.ui.components.InsetGroupedSection
import app.kana.learn.ui.components.KanaDangerBanner
import app.kana.learn.ui.components.TactileBevelButton
import app.kana.learn.ui.components.TactileBevelTextButton
import app.kana.learn.ui.icons.KanaIcons
import app.kana.learn.ui.theme.KanaButtonTone
import app.kana.learn.ui.theme.KanaRadii
import app.kana.learn.ui.theme.KanaSpacing
import app.kana.learn.ui.theme.KanaThemeTokens
import app.kana.learn.ui.theme.KanaType
import app.kana.learn.ui.theme.tabular

/**
 * Settings Cloud Account & Sync section with full A17 compliance:
 * - Sign in with Google to merge local offline progress into Firestore (`kana-db`)
 * - Signed-in profile summary, tabular sync status, manual "Sync now", "Sign out"
 * - Permanent in-app "Delete account" action + destructive confirmation dialog
 */
@Composable
internal fun SettingsAccountSection(
    cloudSync: CloudSyncUiState,
    onSignInWithGoogle: () -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KanaThemeTokens.palette
    val isAx = LocalDensity.current.fontScale >= KanaAlphas.accessibilityFontScaleThreshold
    val innerRadius = KanaRadii.concentric(KanaRadii.card, KanaSpacing.md)
    val badgeIconTint = if (palette.isDark) palette.brandOnFill else palette.studyPlate
    var showDeleteAccountDialog by remember { mutableStateOf(false) }

    val user = cloudSync.user
    val footerCopy = if (user != null) {
        "Progress backs up privately to your Google account and stays available offline. Your name, email, and study data are never shared."
    } else {
        "Sign in with Google anytime to back up progress privately across devices. Your name, email, and study data are never shared."
    }

    InsetGroupedSection(
        modifier = modifier,
        header = "Account & cloud sync",
        cornerRadius = KanaRadii.card,
        footer = footerCopy,
    ) {
        if (user == null) {
            InsetGroupedRow(
                title = "Local backup only",
                subtitle = "Not signed in to Google cloud sync",
                leading = { InsetGroupedIconBadge(KanaIcons.CloudSync, palette.ankiNewBlue, iconTint = badgeIconTint) },
                showDivider = false,
            )
            cloudSync.errorMessage?.let { err ->
                KanaDangerBanner(
                    message = err,
                    cornerRadius = innerRadius,
                    modifier = Modifier.padding(start = KanaSpacing.md, end = KanaSpacing.md, bottom = KanaSpacing.smPlus),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = KanaSpacing.md, end = KanaSpacing.md, bottom = KanaSpacing.md),
            ) {
                TactileBevelButton(
                    onClick = onSignInWithGoogle,
                    tone = KanaButtonTone.BRAND_YUZU,
                    cornerRadius = innerRadius,
                    enabled = !cloudSync.signInInProgress,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = KanaSpacing.minTouchTarget),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(KanaSpacing.sm),
                    ) {
                        Icon(
                            imageVector = KanaIcons.GoogleMark,
                            contentDescription = null,
                            tint = palette.brandOnFill,
                            modifier = Modifier.size(KanaSpacing.inlineIconSize),
                        )
                        Text(
                            text = if (cloudSync.signInInProgress) "Signing in..." else "Continue with Google",
                            color = palette.brandOnFill,
                            style = KanaType.headline.copy(fontWeight = FontWeight.Black),
                        )
                    }
                }
            }
        } else {
            val statusText = formatSyncStatusLabel(cloudSync)
            val statusColor = when (cloudSync.status) {
                SyncStatus.SYNCED -> palette.ankiReviewGreen
                SyncStatus.SYNCING -> palette.brandInk
                SyncStatus.ERROR -> palette.ankiLearnRed
                SyncStatus.OFFLINE_LOCAL -> palette.inkSecondary
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(KanaSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KanaSpacing.md),
            ) {
                Box(
                    modifier = Modifier
                        .size(KanaSpacing.emblemTileSize)
                        .clip(CircleShape)
                        .background(palette.brandSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = user.avatarInitial,
                        color = palette.brandInk,
                        style = KanaType.headline.copy(fontWeight = FontWeight.Black),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs),
                ) {
                    Text(
                        text = user.displayName,
                        color = palette.inkPrimary,
                        style = KanaType.headline,
                        maxLines = if (isAx) Int.MAX_VALUE else 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (user.email.isNotBlank()) {
                        Text(
                            text = user.email,
                            color = palette.inkSecondary,
                            style = KanaType.footnote,
                            maxLines = if (isAx) Int.MAX_VALUE else 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = statusText,
                        color = statusColor,
                        style = KanaType.footnote.tabular(),
                    )
                }
            }

            cloudSync.errorMessage?.let { err ->
                KanaDangerBanner(
                    message = err,
                    cornerRadius = innerRadius,
                    modifier = Modifier.padding(start = KanaSpacing.md, end = KanaSpacing.md, bottom = KanaSpacing.smPlus),
                )
            }

            AdaptiveAccessibilityRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = KanaSpacing.md, end = KanaSpacing.md, bottom = KanaSpacing.md),
                horizontalSpacing = KanaSpacing.smPlus,
                verticalSpacing = KanaSpacing.sm,
                leadingWeight = 1f,
                trailingWeight = 1f,
                leadingContent = {
                    TactileBevelTextButton(
                        text = if (cloudSync.status == SyncStatus.SYNCING) "Syncing..." else "Sync now",
                        onClick = onSyncNow,
                        tone = KanaButtonTone.SURFACE_ELEVATED,
                        cornerRadius = innerRadius,
                        enabled = cloudSync.status != SyncStatus.SYNCING && !cloudSync.deleteInProgress,
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                trailingContent = {
                    TactileBevelTextButton(
                        text = "Sign out",
                        onClick = onSignOut,
                        tone = KanaButtonTone.SURFACE_NEUTRAL,
                        cornerRadius = innerRadius,
                        enabled = !cloudSync.deleteInProgress,
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
            )

            HorizontalDivider(
                modifier = Modifier.padding(start = KanaSpacing.lg),
                thickness = KanaSpacing.hairline,
                color = palette.divider,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = KanaSpacing.buttonTallHeight)
                    .clickable(
                        enabled = !cloudSync.deleteInProgress,
                        role = Role.Button,
                        onClick = { showDeleteAccountDialog = true },
                    )
                    .padding(horizontal = KanaSpacing.md, vertical = KanaSpacing.smPlus),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(KanaSpacing.md),
            ) {
                Icon(
                    imageVector = KanaIcons.AlertCircle,
                    contentDescription = null,
                    tint = palette.ankiLearnRed,
                    modifier = Modifier.size(KanaSpacing.inlineIconSize),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(KanaSpacing.xxs)) {
                    Text(
                        text = if (cloudSync.deleteInProgress) "Deleting account..." else "Delete account",
                        color = palette.ankiLearnRed,
                        style = KanaType.headline,
                    )
                    Text(
                        text = "Remove cloud backup and Google account link",
                        color = palette.inkSecondary,
                        style = KanaType.footnote,
                    )
                }
            }
        }
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            containerColor = palette.studyPlateElevated,
            titleContentColor = palette.inkPrimary,
            textContentColor = palette.inkSecondary,
            title = { Text("Delete cloud account?", style = KanaType.headline) },
            text = {
                Text(
                    "Permanently deletes your Firestore backup and unlinks your Google account from kana. Local progress on this phone stays until you reset.",
                    style = KanaType.subhead,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteAccountDialog = false
                        onDeleteAccount()
                    },
                ) {
                    Text("Delete account", color = palette.ankiLearnRed, style = KanaType.headline)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountDialog = false }) {
                    Text("Cancel", color = palette.ankiNewBlue, style = KanaType.headline)
                }
            },
        )
    }
}

internal fun formatSyncStatusLabel(cloudSync: CloudSyncUiState, nowMs: Long = System.currentTimeMillis()): String {
    return when (cloudSync.status) {
        SyncStatus.SYNCING -> "Syncing to Google cloud..."
        SyncStatus.ERROR -> "Sync paused · Retry when online"
        SyncStatus.OFFLINE_LOCAL -> "Offline mode"
        SyncStatus.SYNCED -> {
            val last = cloudSync.lastSyncedAtMs
            val ageText = if (last == null) {
                "Synced"
            } else {
                val mins = ((nowMs - last).coerceAtLeast(0L) / 60_000L).toInt()
                when {
                    mins < 1 -> "Synced just now"
                    mins < 60 -> "Synced ${mins}m ago"
                    else -> "Synced ${mins / 60}h ago"
                }
            }
            val countLabel = if (cloudSync.syncedCardCount == 1) "1 card" else "${cloudSync.syncedCardCount} cards"
            if (cloudSync.syncedCardCount > 0) "$ageText · $countLabel" else ageText
        }
    }
}
