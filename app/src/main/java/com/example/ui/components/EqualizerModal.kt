package com.example.ui.components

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
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.EQ_BANDS
import com.example.data.model.EqPreset
import com.example.data.model.VocalIsolationMode
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.LocalStrings
import kotlin.math.roundToInt

private val PRESET_OPTIONS = listOf(
    EqPreset.FLAT,
    EqPreset.BASS_BOOST,
    EqPreset.POP,
    EqPreset.ROCK,
    EqPreset.VOCAL,
    EqPreset.ACOUSTIC
)

private val SPEED_OPTIONS = listOf(0.75f, 0.9f, 1f, 1.15f, 1.25f, 1.5f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerModal(
    gainsDb: List<Int>,
    preset: EqPreset,
    playbackRate: Float,
    fastScrubSpeed: Float,
    vocalIsolationMode: VocalIsolationMode = VocalIsolationMode.NORMAL,
    onSelectPreset: (EqPreset) -> Unit,
    onChangeBand: (index: Int, db: Int) -> Unit,
    onChangePlaybackRate: (Float) -> Unit,
    onChangeFastScrubSpeed: (Float) -> Unit,
    onSelectVocalMode: (VocalIsolationMode) -> Unit = {},
    onClose: () -> Unit
) {
    val colors = LocalAppColors.current
    val s = LocalStrings.current
    val haptics = LocalAppHaptics.current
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
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = colors.textStrong,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = s.eqTitle,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textStrong
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val resetInteraction = remember { MutableInteractionSource() }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .springPressScale(resetInteraction, 0.94f)
                            .liquidGlass(shape = CircleShape, elevated = true)
                            .clickable(
                                interactionSource = resetInteraction,
                                indication = ripple(),
                                onClick = {
                                    haptics.confirm()
                                    onSelectPreset(EqPreset.FLAT)
                                    onChangePlaybackRate(1f)
                                    onSelectVocalMode(VocalIsolationMode.NORMAL)
                                }
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("eq_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = s.reset, fontSize = 12.sp, color = colors.textSecondary)
                    }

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
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = s.close,
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = colors.hairlineDivider)

            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Real-Time Vocal & Melody Separator
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(shape = RoundedCornerShape(22.dp), elevated = true)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = colors.textStrong,
                            modifier = Modifier.size(17.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.vocalIsolatorTitle,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textStrong
                            )
                            Text(
                                text = s.vocalIsolatorDesc,
                                fontSize = 11.sp,
                                color = colors.textMuted
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val modes = listOf(
                            Triple(VocalIsolationMode.NORMAL, s.vocalNormalChip, Icons.Rounded.MusicNote),
                            Triple(VocalIsolationMode.KARAOKE_INSTRUMENTAL, s.vocalInstrumentalChip, Icons.Rounded.MusicOff),
                            Triple(VocalIsolationMode.VOCAL_FOCUS, s.vocalFocusChip, Icons.Rounded.Mic)
                        )
                        modes.forEach { (mode, label, icon) ->
                            val selected = vocalIsolationMode == mode
                            val interaction = remember(mode) { MutableInteractionSource() }
                            val shape = RoundedCornerShape(15.dp)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 54.dp)
                                    .springPressScale(interaction, 0.94f)
                                    .liquidGlass(shape = shape, elevated = true, selected = selected)
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = ripple(),
                                        onClick = {
                                            haptics.tap()
                                            onSelectVocalMode(mode)
                                        }
                                    )
                                    .padding(horizontal = 6.dp, vertical = 8.dp)
                                    .testTag("vocal_mode_${mode.name.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) colors.textStrong else colors.textMuted,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) colors.textStrong else colors.textSecondary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = s.eqPresetsTitle,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textMuted
                    )
                    val rows = PRESET_OPTIONS.chunked(3)
                    rows.forEach { rowPresets ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowPresets.forEach { item ->
                                val selected = preset == item
                                val interactionSource = remember { MutableInteractionSource() }
                                val shape = RoundedCornerShape(16.dp)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .springPressScale(interactionSource, 0.94f)
                                        .liquidGlass(shape = shape, elevated = true, selected = selected)
                                        .clickable(
                                            interactionSource = interactionSource,
                                            indication = ripple(),
                                            onClick = {
                                                haptics.tap()
                                                onSelectPreset(item)
                                            }
                                        )
                                        .testTag("eq_preset_${item.name.lowercase()}")
                                ) {
                                    Text(
                                        text = item.label(s.isFa),
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) colors.textStrong else colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(shape = RoundedCornerShape(22.dp), elevated = true)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = s.eqManualTitle,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textMuted
                    )
                    EQ_BANDS.forEachIndexed { idx, band ->
                        val value = gainsDb.getOrElse(idx) { 0 }
                        var lastTickDb by remember { mutableIntStateOf(value) }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.width(68.dp)) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = band.freqLabel,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textStrong
                                    )
                                }
                                Text(
                                    text = band.desc(s.isFa),
                                    fontSize = 11.sp,
                                    color = colors.textSubtle
                                )
                            }

                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Slider(
                                    value = value.toFloat(),
                                    onValueChange = { raw ->
                                        val nextDb = raw.roundToInt()
                                        if (nextDb != lastTickDb) {
                                            lastTickDb = nextDb
                                            haptics.tick()
                                        }
                                        onChangeBand(idx, nextDb)
                                    },
                                    valueRange = -12f..12f,
                                    steps = 23,
                                    colors = SliderDefaults.colors(
                                        thumbColor = colors.textStrong,
                                        activeTrackColor = colors.textStrong,
                                        inactiveTrackColor = colors.sliderInactive
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = if (value > 0) "+$value dB" else "$value dB",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    color = colors.textStrong,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.width(50.dp)
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = s.playbackSpeedTitle,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textMuted
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = "${playbackRate}x",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textStrong
                            )
                        }
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SPEED_OPTIONS.forEach { rate ->
                                val selected = kotlin.math.abs(playbackRate - rate) < 0.01f
                                val interactionSource = remember { MutableInteractionSource() }
                                val shape = RoundedCornerShape(14.dp)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .springPressScale(interactionSource, 0.94f)
                                        .liquidGlass(shape = shape, elevated = true, selected = selected)
                                        .clickable(
                                            interactionSource = interactionSource,
                                            indication = ripple(),
                                            onClick = {
                                                haptics.tap()
                                                onChangePlaybackRate(rate)
                                            }
                                        )
                                        .testTag("speed_option_${rate}")
                                ) {
                                    Text(
                                        text = "${rate}x",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) colors.textStrong else colors.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.size(4.dp))
                    HorizontalDivider(color = colors.hairlineDivider)
                    Spacer(modifier = Modifier.size(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.fastScrubSpeedTitle,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textMuted
                            )
                            Text(
                                text = s.fastScrubSpeedDesc,
                                fontSize = 10.sp,
                                color = colors.textSubtle
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = if (kotlin.math.abs(fastScrubSpeed - 1.5f) < 0.1f) "1.5x" else "2x",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textStrong
                            )
                        }
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(1.5f, 2.0f).forEach { speed ->
                                val selected = kotlin.math.abs(fastScrubSpeed - speed) < 0.1f
                                val interactionSource = remember { MutableInteractionSource() }
                                val shape = RoundedCornerShape(14.dp)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .springPressScale(interactionSource, 0.94f)
                                        .liquidGlass(shape = shape, elevated = true, selected = selected)
                                        .clickable(
                                            interactionSource = interactionSource,
                                            indication = ripple(),
                                            onClick = {
                                                haptics.tap()
                                                onChangeFastScrubSpeed(speed)
                                            }
                                        )
                                        .testTag("eq_fast_scrub_${speed}")
                                ) {
                                    Text(
                                        text = if (speed == 2.0f) "2x" else "1.5x",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colors.textStrong else colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
