package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.AppThemeMode
import com.example.data.model.NotificationStyle
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.LocalStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsModal(
    themeMode: AppThemeMode,
    appLanguage: AppLanguage,
    touchFeedbackEnabled: Boolean,
    reduceMotion: Boolean,
    neutralBackground: Boolean,
    notificationStyle: NotificationStyle,
    fastScrubSpeed: Float,
    trackCount: Int,
    hasAudioPermission: Boolean,
    isScanningDevice: Boolean,
    isImporting: Boolean,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleTouchFeedback: (Boolean) -> Unit,
    onToggleReduceMotion: (Boolean) -> Unit,
    onToggleNeutralBackground: (Boolean) -> Unit,
    onSelectNotificationStyle: (NotificationStyle) -> Unit,
    onSelectFastScrubSpeed: (Float) -> Unit,
    onRescanDevice: () -> Unit,
    onRequestAudioPermission: () -> Unit,
    onImportManually: () -> Unit,
    onLoadStarterTracks: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onClose: () -> Unit
) {
    val colors = LocalAppColors.current
    val s = LocalStrings.current
    val haptics = LocalAppHaptics.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheetState,
        containerColor = colors.sheetBackground,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 18.dp)
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(colors.handleBar)
                    .align(Alignment.CenterHorizontally)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.settingsTitle,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textStrong
                )
                val closeInteraction = remember { MutableInteractionSource() }
                IconButton(
                    onClick = {
                        haptics.tap()
                        onClose()
                    },
                    interactionSource = closeInteraction,
                    modifier = Modifier
                        .size(42.dp)
                        .springPressScale(closeInteraction, 0.90f)
                        .liquidGlass(shape = CircleShape, elevated = true)
                        .testTag("settings_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = s.close,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            HorizontalDivider(color = colors.hairlineDivider)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // 1. Appearance pill selector
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = s.appearanceSection,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textStrong,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LiquidGlassChoiceChip(
                            label = s.themeDarkChip,
                            selected = themeMode == AppThemeMode.DARK,
                            onClick = { onSelectThemeMode(AppThemeMode.DARK) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_theme_dark")
                        )
                        LiquidGlassChoiceChip(
                            label = s.themeLightChip,
                            selected = themeMode == AppThemeMode.LIGHT,
                            onClick = { onSelectThemeMode(AppThemeMode.LIGHT) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_theme_light")
                        )
                        LiquidGlassChoiceChip(
                            label = s.themeSystemChip,
                            selected = themeMode == AppThemeMode.SYSTEM,
                            onClick = { onSelectThemeMode(AppThemeMode.SYSTEM) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_theme_system")
                        )
                    }
                }

                // 2. Language pill selector
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = s.languageSection,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textStrong,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LiquidGlassChoiceChip(
                            label = s.langSystemChip,
                            selected = appLanguage == AppLanguage.SYSTEM,
                            onClick = { onSelectLanguage(AppLanguage.SYSTEM) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_lang_system")
                        )
                        LiquidGlassChoiceChip(
                            label = s.langFaTitle,
                            selected = appLanguage == AppLanguage.FA,
                            onClick = { onSelectLanguage(AppLanguage.FA) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_lang_fa")
                        )
                        LiquidGlassChoiceChip(
                            label = s.langEnTitle,
                            selected = appLanguage == AppLanguage.EN,
                            onClick = { onSelectLanguage(AppLanguage.EN) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_lang_en")
                        )
                    }
                }

                // 3. Experience Toggles (Haptics, Reduce Motion, Neutral Background)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(shape = RoundedCornerShape(24.dp), elevated = true)
                ) {
                    SettingsToggleRow(
                        title = s.touchFeedbackTitle,
                        subtitle = s.touchFeedbackDesc,
                        checked = touchFeedbackEnabled,
                        onCheckedChange = onToggleTouchFeedback,
                        modifier = Modifier.testTag("settings_touch_feedback")
                    )
                    HorizontalDivider(
                        color = colors.hairlineDivider,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                    SettingsToggleRow(
                        title = s.reduceMotionTitle,
                        subtitle = s.reduceMotionDesc,
                        checked = reduceMotion,
                        onCheckedChange = onToggleReduceMotion,
                        modifier = Modifier.testTag("settings_reduce_motion")
                    )
                    HorizontalDivider(
                        color = colors.hairlineDivider,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                    SettingsToggleRow(
                        title = s.neutralBgTitle,
                        subtitle = s.neutralBgDesc,
                        checked = neutralBackground,
                        onCheckedChange = onToggleNeutralBackground,
                        modifier = Modifier.testTag("settings_neutral_bg")
                    )
                }

                // 3b. Notification Style 3-way selector
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = s.notificationStyleSection,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textStrong,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiquidGlassChoiceChip(
                            label = s.notifStyleDarkCardChip,
                            selected = notificationStyle == NotificationStyle.SYSTEM_DARK_CARD,
                            onClick = { onSelectNotificationStyle(NotificationStyle.SYSTEM_DARK_CARD) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_notif_dark_card")
                        )
                        LiquidGlassChoiceChip(
                            label = s.notifStyleCapsuleChip,
                            selected = notificationStyle == NotificationStyle.CUSTOM_CAPSULE,
                            onClick = { onSelectNotificationStyle(NotificationStyle.CUSTOM_CAPSULE) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_notif_capsule")
                        )
                        LiquidGlassChoiceChip(
                            label = s.notifStyleNativeChip,
                            selected = notificationStyle == NotificationStyle.SYSTEM_NATIVE,
                            onClick = { onSelectNotificationStyle(NotificationStyle.SYSTEM_NATIVE) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_notif_native")
                        )
                    }
                    Text(
                        text = when (notificationStyle) {
                            NotificationStyle.SYSTEM_DARK_CARD -> s.notifStyleDarkCardDesc
                            NotificationStyle.CUSTOM_CAPSULE -> s.notifStyleCapsuleDesc
                            NotificationStyle.SYSTEM_NATIVE -> s.notifStyleNativeDesc
                        },
                        fontSize = 11.5.sp,
                        color = colors.textMuted,
                        lineHeight = 17.sp,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }

                // 4. Sound & Playback
                SettingsSection(title = s.audioSection) {
                    SettingsActionRow(
                        icon = Icons.Rounded.Tune,
                        title = s.openEqTitle,
                        subtitle = s.openEqDesc,
                        onClick = {
                            onClose()
                            onOpenEqualizer()
                        },
                        modifier = Modifier.testTag("settings_open_eq")
                    )
                    HorizontalDivider(
                        color = colors.hairlineDivider,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = s.fastScrubSpeedTitle,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textStrong
                            )
                            Text(
                                text = s.fastScrubSpeedDesc,
                                fontSize = 11.sp,
                                color = colors.textSubtle,
                                lineHeight = 16.sp
                            )
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(1.5f, 2.0f).forEach { speed ->
                                    val selected = kotlin.math.abs(fastScrubSpeed - speed) < 0.1f
                                    val chipInteraction = remember { MutableInteractionSource() }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 42.dp)
                                            .springPressScale(chipInteraction, 0.94f)
                                            .liquidGlass(shape = RoundedCornerShape(14.dp), elevated = true, selected = selected)
                                            .clickable(
                                                interactionSource = chipInteraction,
                                                indication = ripple(),
                                                onClick = {
                                                    haptics.tap()
                                                    onSelectFastScrubSpeed(speed)
                                                }
                                            )
                                            .testTag("settings_fast_scrub_${speed}")
                                    ) {
                                        Text(
                                            text = if (speed == 2.0f) "2x" else "1.5x",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 13.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) colors.textStrong else colors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Device Music Library
                SettingsSection(title = s.librarySection) {
                    if (!hasAudioPermission) {
                        SettingsActionRow(
                            icon = Icons.Rounded.LibraryMusic,
                            title = s.permissionTitle,
                            subtitle = s.permissionDesc,
                            onClick = {
                                onClose()
                                onRequestAudioPermission()
                            },
                            modifier = Modifier.testTag("settings_grant_permission")
                        )
                        HorizontalDivider(
                            color = colors.hairlineDivider,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                    SettingsActionRow(
                        icon = Icons.Rounded.Refresh,
                        title = s.rescanDeviceTitle,
                        subtitle = if (isScanningDevice) s.scanningLibrary else s.rescanDeviceDesc(trackCount),
                        trailing = if (isScanningDevice) {
                            {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.textStrong
                                )
                            }
                        } else null,
                        enabled = !isScanningDevice,
                        onClick = {
                            if (hasAudioPermission) onRescanDevice()
                            else {
                                onClose()
                                onRequestAudioPermission()
                            }
                        },
                        modifier = Modifier.testTag("settings_rescan_library")
                    )
                    HorizontalDivider(
                        color = colors.hairlineDivider,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.FolderOpen,
                        title = s.importManuallyTitle,
                        subtitle = s.importManuallyDesc,
                        enabled = !isImporting,
                        onClick = {
                            onClose()
                            onImportManually()
                        },
                        modifier = Modifier.testTag("settings_import_manual")
                    )
                    HorizontalDivider(
                        color = colors.hairlineDivider,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.MusicNote,
                        title = s.loadStarterTracksBtn,
                        subtitle = null,
                        enabled = !isImporting,
                        onClick = {
                            onLoadStarterTracks()
                            onClose()
                        },
                        modifier = Modifier.testTag("settings_load_starter")
                    )
                }

                // 6. About
                SettingsSection(title = s.aboutSection) {
                    SettingsActionRow(
                        icon = Icons.Rounded.Info,
                        title = s.brandName,
                        subtitle = s.versionLabel,
                        onClick = {},
                        enabled = false
                    )
                    HorizontalDivider(
                        color = colors.hairlineDivider,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.Person,
                        title = s.developerLabel,
                        subtitle = null,
                        trailing = {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Box(
                                    modifier = Modifier
                                        .liquidGlass(shape = CircleShape, elevated = true, selected = true)
                                        .padding(horizontal = 13.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "@Espierz",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textStrong
                                    )
                                }
                            }
                        },
                        onClick = {
                            val openedTelegram = runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("tg://resolve?domain=Espierz"))
                                )
                                true
                            }.getOrDefault(false)
                            if (!openedTelegram) {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/Espierz"))
                                    )
                                }
                            }
                        },
                        modifier = Modifier.testTag("settings_developer_telegram")
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    val colors = LocalAppColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textMuted,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(shape = RoundedCornerShape(24.dp), elevated = true)
        ) {
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAppColors.current
    val haptics = LocalAppHaptics.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp)
            .clickable {
                haptics.tick()
                onCheckedChange(!checked)
            }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 14.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textStrong,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = colors.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        LiquidGlassSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = LocalAppColors.current
    val haptics = LocalAppHaptics.current
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .then(
                if (enabled) Modifier.springPressScale(interactionSource, 0.98f) else Modifier
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = {
                    haptics.tap()
                    onClick()
                }
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .liquidGlass(shape = RoundedCornerShape(12.dp), elevated = true)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.textStrong,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = colors.textMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}
