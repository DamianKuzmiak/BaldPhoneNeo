package app.baldphone.neo.ui.dialogs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinRecoveryDialogTest {
    private val modules = 41

    @Test
    fun qrSizePx_isWholeMultipleOfModules() {
        listOf(480, 720, 1080, 1440).forEach { shorterSide ->
            assertEquals(0, PinRecoveryDialog.qrSizePx(shorterSide, modules) % modules)
        }
    }

    @Test
    fun qrSizePx_fitsWithinSeventyPercentOfShorterSide() {
        assertEquals(738, PinRecoveryDialog.qrSizePx(1080, modules)) // limit 756 -> 18 px/module
        assertEquals(492, PinRecoveryDialog.qrSizePx(720, modules)) // limit 504 -> 12 px/module
        assertTrue(PinRecoveryDialog.qrSizePx(1440, modules) <= (1440 * 0.7f).toInt())
    }

    @Test
    fun qrSizePx_neverBelowOnePixelPerModule() {
        assertEquals(modules, PinRecoveryDialog.qrSizePx(100, modules))
    }
}
