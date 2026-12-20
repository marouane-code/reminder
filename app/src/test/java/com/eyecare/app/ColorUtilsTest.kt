package com.eyecare.app

import com.eyecare.app.domain.util.ColorUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorUtilsTest {

    @Test
    fun validatesAndConvertsHexColors() {
        assertTrue(ColorUtils.isValidHex("#0D7C7B"))
        assertTrue(ColorUtils.isValidHex("FF1E88E5"))
        assertFalse(ColorUtils.isValidHex("#XYZ123"))
        assertFalse(ColorUtils.isValidHex("#123"))

        val parsed = ColorUtils.parseHexColor("#1E88E5")
        assertEquals("#1E88E5", ColorUtils.colorToHex(parsed))
    }

    @Test
    fun choosesAccessibleForegroundColor() {
        val darkBg = ColorUtils.parseHexColor("#102027")
        val lightBg = ColorUtils.parseHexColor("#FFFFFF")
        assertEquals("#FFFFFF", ColorUtils.colorToHex(ColorUtils.contentColorFor(darkBg)))
        assertEquals("#102027", ColorUtils.colorToHex(ColorUtils.contentColorFor(lightBg)))
    }
}
