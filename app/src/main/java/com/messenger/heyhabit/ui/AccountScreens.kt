package com.messenger.heyhabit.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.messenger.heyhabit.HabitViewModel
import com.messenger.heyhabit.R
import com.messenger.heyhabit.data.Appearance
import com.messenger.heyhabit.data.AvatarCrop
import com.messenger.heyhabit.data.LocalMedia
import com.messenger.heyhabit.data.Preferences

@Composable
internal fun MenuScreen(
    onSettings: () -> Unit,
    onSupport: () -> Unit,
    onResources: () -> Unit,
    onOpenFailed: () -> Unit
) {
    val context = LocalContext.current
    val shareTitle = stringResource(R.string.share)
    val shareText = stringResource(R.string.share_text)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 30.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            stringResource(R.string.menu), Modifier.padding(top = 22.dp, bottom = 28.dp),
            color = palette.headline, fontSize = 42.sp, fontWeight = FontWeight.Medium
        )
        MenuItem(R.drawable.menu_settings, R.string.settings, R.string.settings_description, onSettings)
        MenuItem(R.drawable.menu_support, R.string.support, R.string.support_description, onSupport)
        MenuItem(R.drawable.menu_info, R.string.resources, R.string.resources_description, onResources)
        MenuItem(R.drawable.menu_share, R.string.share, R.string.share_description) {
            context.sharePlainText(shareTitle, shareText, onOpenFailed)
        }
    }
}

internal fun Context.sharePlainText(title: String, message: String, onOpenFailed: () -> Unit) {
    val text = listOf(message, getString(R.string.share_url)).filter { it.isNotBlank() }.joinToString("\n")
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    try {
        startActivity(Intent.createChooser(intent, title))
    } catch (_: ActivityNotFoundException) {
        onOpenFailed()
    }
}

@Composable
internal fun ProfileScreen(
    preferences: Preferences, media: LocalMedia, onEdit: () -> Unit, onSettings: () -> Unit,
    reminder: @Composable () -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 30.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text(stringResource(R.string.your_profile), color = palette.muted, fontSize = 17.sp)
        Box(Modifier.size(132.dp)) {
            LocalPhoto(
                media, preferences.avatar, Modifier.fillMaxSize().clip(CircleShape),
                maxSide = 400, crop = preferences.avatarCrop
            ) {
                Box(
                    Modifier.fillMaxSize().background(palette.frost, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    GlyphIcon(Glyph.PERSON, Modifier.size(43.dp), palette.subduedInk(Color(0xff757578)))
                }
            }
            Box(
                Modifier.align(Alignment.BottomEnd).padding(5.dp).size(27.dp)
                    .background(palette.profileIndicator, CircleShape).border(3.dp, palette.border, CircleShape)
            )
        }
        val name = preferences.profileName.ifBlank { stringResource(R.string.default_profile_name) }
        Text(
            stringResource(R.string.profile_greeting, name), color = palette.headline,
            fontSize = 29.sp, lineHeight = 34.sp, textAlign = TextAlign.Center
        )
        SilverButton(stringResource(R.string.edit), onEdit, Modifier.padding(bottom = 10.dp))
        MenuItem(R.drawable.menu_settings, R.string.settings, R.string.settings_description, onSettings)
        reminder()
    }
}

@Composable
internal fun ProfileEditor(
    preferences: Preferences, busy: Boolean, model: HabitViewModel, scale: ReferenceScale, onBack: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf(preferences.profileName) }
    var selection by rememberSaveable { mutableStateOf<String?>(null) }
    var removed by rememberSaveable { mutableStateOf(false) }
    var crop by rememberSaveable(stateSaver = AvatarCropSaver) { mutableStateOf(preferences.avatarCrop) }
    var cropping by rememberSaveable { mutableStateOf(false) }
    var cropSource by rememberSaveable { mutableStateOf<String?>(null) }
    val file = preferences.avatar?.takeUnless { removed }
    val photo = selection?.let(Uri::parse)
    EditorPage(
        title = stringResource(R.string.edit_profile), onBack = onBack,
        action = stringResource(R.string.save), enabled = !busy,
        onSave = { model.saveProfile(name.trim(), photo, removed, crop, onBack) }
    ) {
        ProfilePhotoEditor(
            model.media, file, photo, crop, enabled = !busy,
            onPick = {
                cropSource = it.toString()
                cropping = true
            },
            onCrop = {
                cropSource = selection
                cropping = true
            },
            onRemove = {
                selection = null
                removed = true
                crop = AvatarCrop()
            }
        )
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            ReferenceTextField(
                name, { name = it.take(50) }, stringResource(R.string.profile_name),
                scale, Modifier.size(scale.dp(900), scale.dp(230)), enabled = !busy, singleLine = true
            )
        }
    }
    if (cropping) {
        AvatarCropDialog(
            model.media, file, cropSource?.let(Uri::parse),
            initialCrop = if (cropSource == selection) crop else AvatarCrop(),
            onDismiss = { cropping = false },
            onApply = {
                selection = cropSource
                removed = false
                crop = it
                cropping = false
            }
        )
    }
}

@Composable
internal fun SettingsScreen(
    appearance: Appearance,
    busy: Boolean,
    onAppearance: (Appearance) -> Unit,
    onBack: () -> Unit
) {
    val feedback = LocalHapticFeedback.current
    fun selectPalette(next: Appearance) {
        if (busy || next == appearance) return
        feedback.performHapticFeedback(HapticFeedbackType.SegmentTick)
        onAppearance(next)
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeading(stringResource(R.string.settings), onBack)
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SettingsGroup(stringResource(R.string.theme)) {
                Column(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (options in themeOptions.chunked(2)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            for (option in options) {
                                ThemeTile(
                                    option, option.appearance == appearance, enabled = !busy,
                                    onSelect = { selectPalette(option.appearance) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
                RadioRow(stringResource(R.string.theme_system), appearance == Appearance.SYSTEM, enabled = !busy) {
                    selectPalette(Appearance.SYSTEM)
                }
            }
        }
    }
}

@Composable
internal fun HelpScreen(showResources: Boolean, onBack: () -> Unit, onOpenFailed: () -> Unit) {
    val context = LocalContext.current
    val title = if (showResources) R.string.resources else R.string.support
    Column(Modifier.fillMaxSize()) {
        ScreenHeading(stringResource(title), onBack)
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showResources) {
                HelpTopic(R.string.help_goal_title, R.string.help_goal_body)
                HelpTopic(R.string.widgets, R.string.help_widget_body)
            } else {
                HelpTopic(R.string.help_storage_title, R.string.help_storage_body)
                HelpTopic(R.string.help_day_title, R.string.help_day_body)
                SilverButton(stringResource(R.string.android_help), onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, "https://support.google.com/android/".toUri())
                    try {
                        context.startActivity(intent)
                    } catch (_: ActivityNotFoundException) {
                        onOpenFailed()
                    }
                })
            }
        }
    }
}

@Composable
private fun MenuItem(icon: Int, label: Int, description: Int, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().silver(CardShape, raised = true, fill = palette.menuTile)
            .actionButton(onClick = onClick)
            .heightIn(min = 70.dp).padding(horizontal = 17.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Image(painterResource(icon), null, Modifier.size(34.dp), colorFilter = palette.artworkTint)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(stringResource(label), color = palette.ink, fontSize = 19.sp, fontWeight = FontWeight.Medium)
            Text(stringResource(description), color = palette.secondaryInk, fontSize = 13.sp, lineHeight = 17.sp)
        }
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().silver(CardShape).padding(14.dp).selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(title, Modifier.padding(horizontal = 6.dp), color = palette.ink, fontSize = 17.sp, fontWeight = FontWeight.Medium)
        content()
    }
}

@Composable
private fun ThemeTile(
    option: ThemeOption,
    selected: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier.clip(shape).actionChoice(selected, enabled = enabled, onClick = onSelect)
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            Modifier.fillMaxWidth().height(62.dp).clip(shape).border(
                if (selected) 2.dp else 1.dp,
                if (selected) palette.selection else palette.shadow.copy(alpha = 0.13f),
                shape
            )
        ) {
            Row(Modifier.matchParentSize()) {
                Box(Modifier.weight(1f).fillMaxHeight().background(option.colors.background))
                Box(Modifier.weight(1f).fillMaxHeight().background(option.colors.tileTint))
            }
            if (selected) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding(6.dp).size(22.dp)
                        .background(palette.border, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    GlyphIcon(Glyph.CHECK, Modifier.size(13.dp), palette.selection)
                }
            }
        }
        Text(stringResource(option.label), Modifier.padding(horizontal = 4.dp), color = palette.ink, fontSize = 14.sp)
    }
}

@Composable
private fun RadioRow(title: String, selected: Boolean, enabled: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(CardShape)
            .actionChoice(selected, enabled = enabled, onClick = onSelect)
            .heightIn(min = 46.dp).padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected, onClick = null, enabled = enabled,
            colors = androidx.compose.material3.RadioButtonDefaults.colors(
                selectedColor = palette.selection, unselectedColor = palette.secondaryInk
            )
        )
        Text(title, color = palette.ink, fontSize = 15.sp)
    }
}

@Composable
private fun HelpTopic(title: Int, body: Int) {
    Column(
        Modifier.fillMaxWidth().silver(CardShape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(stringResource(title), color = palette.ink, fontSize = 18.sp, fontWeight = FontWeight.Medium)
        Text(stringResource(body), color = palette.secondaryInk, fontSize = 15.sp, lineHeight = 21.sp)
    }
}
