package id.web.velxid.play.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class X11KeysymsTest {

    @Test
    fun functionKeysF1ThroughF12HaveExpectedX11Keysyms() {
        val expected = listOf(
            X11Keysyms.F1,
            X11Keysyms.F2,
            X11Keysyms.F3,
            X11Keysyms.F4,
            X11Keysyms.F5,
            X11Keysyms.F6,
            X11Keysyms.F7,
            X11Keysyms.F8,
            X11Keysyms.F9,
            X11Keysyms.F10,
            X11Keysyms.F11,
            X11Keysyms.F12
        )
        assertEquals(0xFFBE, expected.first())
        assertEquals(0xFFC9, expected.last())
        expected.forEachIndexed { idx, sym ->
            assertEquals(0xFFBE + idx, sym)
        }

        val catalogFn = X11Keysyms.filterCatalog(KeyCategory.FUNCTION, "")
        assertEquals(12, catalogFn.size)
        for (i in 1..12) {
            val opt = catalogFn[i - 1]
            assertEquals("F$i", opt.defaultLabel)
            assertEquals(ControlAction.Key(0xFFBE + (i - 1), "F$i"), opt.action)
        }
    }

    @Test
    fun catalogContainsAllLettersAndDigits() {
        val letters = X11Keysyms.filterCatalog(KeyCategory.LETTER, "")
        assertEquals(26, letters.size)
        assertEquals(('A'..'Z').map { it.toString() }, letters.map { it.defaultLabel })
        assertEquals(
            ('a'..'z').map { it.code },
            letters.map { (it.action as ControlAction.Key).keysym }
        )

        val digits = X11Keysyms.filterCatalog(KeyCategory.NUMBER, "")
        assertEquals(10, digits.size)
        assertEquals(('0'..'9').map { it.toString() }, digits.map { it.defaultLabel })
    }

    @Test
    fun catalogContainsSystemNavigationAndMouseActions() {
        val systemLabels = X11Keysyms.filterCatalog(KeyCategory.SYSTEM, "")
            .map { it.action.label }
            .toSet()
        val requiredSystem = setOf(
            "ESC", "TAB", "SHIFT", "CTRL", "ALT", "SPACE", "ENTER",
            "BACKSPACE", "DELETE", "INSERT", "HOME", "END", "PGUP", "PGDN",
            "UP", "DOWN", "LEFT", "RIGHT", "/", "~", "-", "=", "[", "]"
        )
        assertTrue(systemLabels.containsAll(requiredSystem))

        val mouseActions = X11Keysyms.filterCatalog(KeyCategory.MOUSE, "")
            .map { it.action as ControlAction.Mouse }
            .associate { it.label to it.buttonMask }
        assertEquals(1, mouseActions["LMB"])
        assertEquals(4, mouseActions["RMB"])
        assertEquals(2, mouseActions["MMB"])
        assertEquals(8, mouseActions["Scroll Up"])
        assertEquals(16, mouseActions["Scroll Down"])
    }

    @Test
    fun filterCatalogMatchesCaseInsensitiveAndSearchTerms() {
        val f3 = X11Keysyms.filterCatalog(null, "f3")
        assertEquals(1, f3.size)
        assertEquals("F3", f3.first().action.label)

        val scroll = X11Keysyms.filterCatalog(KeyCategory.MOUSE, "scroll")
        assertEquals(2, scroll.size)

        val arrows = X11Keysyms.filterCatalog(KeyCategory.SYSTEM, "panah")
        assertEquals(4, arrows.size)

        val none = X11Keysyms.filterCatalog(KeyCategory.FUNCTION, "scroll")
        assertTrue(none.isEmpty())
    }
}
