package com.messenger.heyhabit.data

import kotlin.math.roundToInt

internal const val AvatarMaxZoom = 4f

data class AvatarCrop(
    val centerX: Float = 0.5f,
    val centerY: Float = 0.5f,
    val zoom: Float = 1f
) {
    internal fun constrained(width: Int, height: Int): AvatarCrop {
        val safeZoom = if (zoom.isFinite()) zoom.coerceIn(1f, AvatarMaxZoom) else 1f
        val halfSide = minOf(width, height) / (safeZoom * 2f)
        val halfWidth = halfSide / width
        val halfHeight = halfSide / height
        return AvatarCrop(
            (if (centerX.isFinite()) centerX else 0.5f).coerceIn(halfWidth, 1f - halfWidth),
            (if (centerY.isFinite()) centerY else 0.5f).coerceIn(halfHeight, 1f - halfHeight),
            safeZoom
        )
    }

    internal fun rectangle(width: Int, height: Int): AvatarCropRect {
        val crop = constrained(width, height)
        val side = (minOf(width, height) / crop.zoom).roundToInt().coerceAtLeast(1)
        val left = (crop.centerX * width - side / 2f).roundToInt().coerceIn(0, width - side)
        val top = (crop.centerY * height - side / 2f).roundToInt().coerceIn(0, height - side)
        return AvatarCropRect(left, top, side)
    }
}

internal data class AvatarCropRect(val left: Int, val top: Int, val side: Int)
