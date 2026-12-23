package com.messenger.heyhabit

import com.messenger.heyhabit.data.AvatarCrop
import com.messenger.heyhabit.data.AvatarCropRect
import org.junit.Assert.assertEquals
import org.junit.Test

class AvatarCropTest {
    @Test
    fun defaultCropPreservesCenteredAvatars() {
        assertEquals(AvatarCropRect(200, 0, 800), AvatarCrop().rectangle(1200, 800))
        assertEquals(AvatarCropRect(0, 200, 800), AvatarCrop().rectangle(800, 1200))
    }

    @Test
    fun zoomAndPanKeepEveryEdgeInsideThePhoto() {
        val crop = AvatarCrop(centerX = 1.1f, centerY = -0.1f, zoom = 8f)
        assertEquals(AvatarCropRect(1000, 0, 200), crop.rectangle(1200, 800))
        assertEquals(4f, crop.constrained(1200, 800).zoom, 0f)
        assertEquals(AvatarCropRect(0, 600, 200), crop.copy(centerX = 0f, centerY = 1f).rectangle(1200, 800))
    }

    @Test
    fun normalizedCropMatchesThePreviewAtAnotherResolution() {
        val crop = AvatarCrop(centerX = 0.75f, centerY = 0.25f, zoom = 2f)
        assertEquals(AvatarCropRect(700, 0, 400), crop.rectangle(1200, 800))
        assertEquals(AvatarCropRect(350, 0, 200), crop.rectangle(600, 400))
        assertEquals(AvatarCropRect(0, 0, 1), crop.rectangle(1, 1))
    }
}
