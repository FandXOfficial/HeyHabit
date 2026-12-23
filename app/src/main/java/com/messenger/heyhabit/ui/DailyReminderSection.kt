package com.messenger.heyhabit.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.messenger.heyhabit.R
import com.messenger.heyhabit.ReminderAccess

@Composable
internal fun DailyReminderSection(
    minuteOfDay: Int?,
    access: ReminderAccess,
    busy: Boolean,
    onSave: (Int?, () -> Unit) -> Unit,
    onEnableNotifications: () -> Unit,
    onAllowExactTime: () -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var hours by rememberSaveable { mutableStateOf("") }
    var minutes by rememberSaveable { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val savedTime = minuteOfDay ?: 20 * 60
    val hour = hours.toIntOrNull()?.takeIf { it in 0..23 }
    val minute = minutes.toIntOrNull()?.takeIf { it in 0..59 }
    fun closeEditor() {
        focus.clearFocus()
        expanded = false
    }

    Column(Modifier.fillMaxWidth().silver(CardShape, raised = true, fill = palette.menuTile)) {
        Row(
            Modifier.fillMaxWidth().actionButton(enabled = !busy) {
                if (expanded) {
                    closeEditor()
                } else {
                    hours = (savedTime / 60).toString().padStart(2, '0')
                    minutes = (savedTime % 60).toString().padStart(2, '0')
                    expanded = true
                }
            }.heightIn(min = 70.dp).padding(horizontal = 17.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(painterResource(R.drawable.reference_bell), null, Modifier.size(34.dp), colorFilter = palette.artworkTint)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(stringResource(R.string.reminder_title), color = palette.ink, fontSize = 19.sp)
                Text(
                    if (minuteOfDay == null) stringResource(R.string.reminder_pick)
                    else stringResource(R.string.reminder_active, minuteOfDay / 60, minuteOfDay % 60),
                    color = palette.secondaryInk, fontSize = 13.sp, lineHeight = 17.sp
                )
            }
        }
        AnimatedVisibility(
            expanded, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    ReminderTimeField(stringResource(R.string.reminder_hours), hours, !busy) { hours = it }
                    ReminderTimeField(stringResource(R.string.reminder_minutes), minutes, !busy) { minutes = it }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (minuteOfDay != null) {
                        SilverButton(
                            stringResource(R.string.reminder_disable), { onSave(null, ::closeEditor) }, enabled = !busy
                        )
                    }
                    SilverButton(
                        stringResource(R.string.save),
                        {
                            if (hour != null && minute != null) onSave(hour * 60 + minute, ::closeEditor)
                        },
                        enabled = hour != null && minute != null && !busy
                    )
                }
            }
        }
        if (minuteOfDay != null && (!access.notifications || !access.exact)) {
            Column(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!access.notifications) {
                    SilverButton(stringResource(R.string.reminder_allow_notifications), onEnableNotifications)
                } else {
                    Text(
                        stringResource(R.string.reminder_late), color = palette.secondaryInk,
                        fontSize = 13.sp, lineHeight = 17.sp, textAlign = TextAlign.Center
                    )
                    SilverButton(stringResource(R.string.reminder_allow_exact), onAllowExactTime)
                }
            }
        }
    }
}

@Composable
private fun ReminderTimeField(label: String, value: String, enabled: Boolean, onChange: (String) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = palette.secondaryInk, fontSize = 13.sp)
        BasicTextField(
            value, { input -> onChange(input.filter { it in '0'..'9' }.take(2)) },
            Modifier.size(width = 70.dp, height = 48.dp).silver(CardShape, fill = palette.controlGlass)
                .semantics { contentDescription = label },
            enabled = enabled, singleLine = true,
            textStyle = InvolveText.copy(color = palette.ink, fontSize = 19.sp, textAlign = TextAlign.Center),
            cursorBrush = SolidColor(palette.glyph),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            decorationBox = { input ->
                Box(Modifier.fillMaxWidth().padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
                    input()
                }
            }
        )
    }
}
