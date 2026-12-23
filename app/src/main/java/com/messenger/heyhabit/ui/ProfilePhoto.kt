package com.messenger.heyhabit.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.messenger.heyhabit.R
import com.messenger.heyhabit.data.AvatarCrop
import com.messenger.heyhabit.data.AvatarMaxZoom
import com.messenger.heyhabit.data.LocalMedia
import kotlin.math.roundToInt

internal val AvatarCropSaver = listSaver<AvatarCrop, Float>(
    save = { listOf(it.centerX, it.centerY, it.zoom) },
    restore = { AvatarCrop(it[0], it[1], it[2]) }
)

@Composable
internal fun ProfilePhotoEditor(
    media: LocalMedia,
    file: String?,
    source: Uri?,
    crop: AvatarCrop,
    enabled: Boolean,
    onPick: (Uri) -> Unit,
    onCrop: () -> Unit,
    onRemove: () -> Unit
) {
    val focus = LocalFocusManager.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPick(uri)
    }
    val hasPhoto = file != null || source != null
    Box(
        Modifier.fillMaxWidth().heightIn(min = 205.dp).clip(CardShape)
            .background(palette.tintSurface(Color(0xfff3f3f4), 0.32f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (hasPhoto) {
                LocalPhoto(
                    media, file, Modifier.size(132.dp).clip(CircleShape).background(palette.frost),
                    uri = source, maxSide = 400, crop = crop
                ) {}
            }
            SilverButton(
                stringResource(if (hasPhoto) R.string.replace_photo else R.string.choose_photo),
                onClick = {
                    focus.clearFocus()
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                enabled = enabled
            )
        }
    }
    if (hasPhoto) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            TextButton(
                onClick = {
                    focus.clearFocus()
                    onCrop()
                },
                enabled = enabled
            ) {
                Text(stringResource(R.string.avatar_crop))
            }
            TextButton(onClick = onRemove, enabled = enabled) { Text(stringResource(R.string.remove_photo)) }
        }
    }
}

@Composable
internal fun AvatarCropDialog(
    media: LocalMedia,
    file: String?,
    source: Uri?,
    initialCrop: AvatarCrop,
    onDismiss: () -> Unit,
    onApply: (AvatarCrop) -> Unit
) {
    var crop by rememberSaveable(stateSaver = AvatarCropSaver) { mutableStateOf(initialCrop) }
    var loading by remember { mutableStateOf(true) }
    var image by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(media, file, source) {
        loading = true
        image = media.load(file, source)?.asImageBitmap()
        loading = false
    }
    val current = image
    val zoomLabel = stringResource(R.string.avatar_zoom)
    val controlColor = palette.selection
    Dialog(onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BoxWithConstraints(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
            val panelWidth = maxWidth.coerceAtMost(390.dp)
            val aperture = minOf(panelWidth - 36.dp, maxHeight - 205.dp, 320.dp).coerceAtLeast(1.dp)
            Column(
                Modifier.width(panelWidth).silver(PanelShape).verticalScroll(rememberScrollState()).padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(stringResource(R.string.avatar_crop), color = palette.ink, fontSize = 21.sp)
                Box(
                    Modifier.size(aperture).clip(CircleShape).background(palette.frost)
                        .border(1.dp, palette.border, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        current != null -> {
                            Canvas(
                                Modifier.fillMaxSize().pointerInput(current) {
                                    detectTransformGestures { centroid, pan, zoomChange, _ ->
                                        val previous = crop.constrained(current.width, current.height)
                                        val zoom = (previous.zoom * zoomChange).coerceIn(1f, AvatarMaxZoom)
                                        val shortestSide = minOf(current.width, current.height).toFloat()
                                        val oldSide = shortestSide / previous.zoom
                                        val newSide = shortestSide / zoom
                                        val viewSide = size.width.toFloat().coerceAtLeast(1f)
                                        val anchor = centroid / viewSide - Offset(0.5f, 0.5f)
                                        val shift = anchor * (oldSide - newSide) - pan * (newSide / viewSide)
                                        crop = AvatarCrop(
                                            previous.centerX + shift.x / current.width,
                                            previous.centerY + shift.y / current.height,
                                            zoom
                                        ).constrained(current.width, current.height)
                                    }
                                }
                            ) {
                                val (left, top, side) = crop.rectangle(current.width, current.height)
                                drawImage(
                                    current,
                                    srcOffset = IntOffset(left, top),
                                    srcSize = IntSize(side, side),
                                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
                                )
                            }
                        }
                        loading -> CircularProgressIndicator(Modifier.size(32.dp), color = controlColor)
                        else -> Text(
                            stringResource(R.string.avatar_open_failed), Modifier.padding(15.dp),
                            color = palette.ink, fontSize = 14.sp, textAlign = TextAlign.Center
                        )
                    }
                }
                Text(stringResource(R.string.avatar_crop_hint), color = palette.secondaryInk, fontSize = 13.sp)
                Column(Modifier.fillMaxWidth()) {
                    Text(zoomLabel, color = palette.ink, fontSize = 14.sp)
                    Slider(
                        value = crop.zoom.coerceIn(1f, AvatarMaxZoom),
                        onValueChange = { zoom ->
                            if (current != null) crop = crop.copy(zoom = zoom).constrained(current.width, current.height)
                        },
                        modifier = Modifier.semantics { contentDescription = zoomLabel },
                        enabled = current != null,
                        valueRange = 1f..AvatarMaxZoom,
                        colors = SliderDefaults.colors(
                            thumbColor = controlColor,
                            activeTrackColor = controlColor,
                            inactiveTrackColor = palette.tintSurface(Color(0xffd0dad1), 0.65f)
                        )
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SilverButton(stringResource(R.string.cancel), onDismiss)
                    SilverButton(
                        stringResource(R.string.avatar_crop_apply),
                        onClick = {
                            if (current != null) onApply(crop.constrained(current.width, current.height))
                        },
                        enabled = current != null
                    )
                }
            }
        }
    }
}
