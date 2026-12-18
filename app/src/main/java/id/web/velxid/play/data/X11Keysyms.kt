package id.web.velxid.play.data

enum class KeyCategory(val label: String) {
    FUNCTION("Fungsi (F1–F12)"),
    LETTER("Huruf (A–Z)"),
    NUMBER("Angka (0–9)"),
    SYSTEM("Sistem & Navigasi"),
    MOUSE("Mouse")
}

data class KeyBindingOption(
    val action: ControlAction,
    val category: KeyCategory,
    val defaultLabel: String = action.label,
    val searchTerms: String = ""
)

object X11Keysyms {
    const val BACKSPACE = 0xFF08
    const val TAB = 0xFF09
    const val RETURN = 0xFF0D
    const val ESCAPE = 0xFF1B
    const val SPACE = 0x0020

    const val HOME = 0xFF50
    const val LEFT = 0xFF51
    const val UP = 0xFF52
    const val RIGHT = 0xFF53
    const val DOWN = 0xFF54
    const val PAGE_UP = 0xFF55
    const val PAGE_DOWN = 0xFF56
    const val END = 0xFF57
    const val INSERT = 0xFF63
    const val DELETE = 0xFFFF

    const val F1 = 0xFFBE
    const val F2 = 0xFFBF
    const val F3 = 0xFFC0
    const val F4 = 0xFFC1
    const val F5 = 0xFFC2
    const val F6 = 0xFFC3
    const val F7 = 0xFFC4
    const val F8 = 0xFFC5
    const val F9 = 0xFFC6
    const val F10 = 0xFFC7
    const val F11 = 0xFFC8
    const val F12 = 0xFFC9

    const val SHIFT_L = 0xFFE1
    const val CONTROL_L = 0xFFE3
    const val ALT_L = 0xFFE9

    // RFB PointerEvent button-mask bits
    const val MOUSE_LMB = 1
    const val MOUSE_MMB = 2
    const val MOUSE_RMB = 4
    const val MOUSE_SCROLL_UP = 8
    const val MOUSE_SCROLL_DOWN = 16

    fun fromChar(ch: Char): Int = when (ch) {
        '\n', '\r' -> RETURN
        '\t' -> TAB
        '\b' -> BACKSPACE
        in ' '..'~' -> ch.code
        else -> 0x01000000 or ch.code
    }

    private val functionOptions: List<KeyBindingOption> = listOf(
        F1 to "F1",
        F2 to "F2",
        F3 to "F3",
        F4 to "F4",
        F5 to "F5",
        F6 to "F6",
        F7 to "F7",
        F8 to "F8",
        F9 to "F9",
        F10 to "F10",
        F11 to "F11",
        F12 to "F12"
    ).map { (sym, name) ->
        KeyBindingOption(
            action = ControlAction.Key(sym, name),
            category = KeyCategory.FUNCTION,
            defaultLabel = name,
            searchTerms = "fungsi function $name"
        )
    }

    private val letterOptions: List<KeyBindingOption> = ('A'..'Z').map { upper ->
        val label = upper.toString()
        KeyBindingOption(
            action = ControlAction.Key(upper.lowercaseChar().code, label),
            category = KeyCategory.LETTER,
            defaultLabel = label,
            searchTerms = "huruf letter $label"
        )
    }

    private val numberOptions: List<KeyBindingOption> = ('0'..'9').map { digit ->
        val label = digit.toString()
        KeyBindingOption(
            action = ControlAction.Key(digit.code, label),
            category = KeyCategory.NUMBER,
            defaultLabel = label,
            searchTerms = "angka number digit slot $label"
        )
    }

    private val systemOptions: List<KeyBindingOption> = listOf(
        KeyBindingOption(ControlAction.Key(ESCAPE, "ESC"), KeyCategory.SYSTEM, "ESC", "escape keluar batal"),
        KeyBindingOption(ControlAction.Key(TAB, "TAB"), KeyCategory.SYSTEM, "TAB", "tabulasi"),
        KeyBindingOption(ControlAction.Key(SHIFT_L, "SHIFT"), KeyCategory.SYSTEM, "SHIFT", "shift_l sneak jongkok"),
        KeyBindingOption(ControlAction.Key(CONTROL_L, "CTRL"), KeyCategory.SYSTEM, "CTRL", "control_l control sprint lari"),
        KeyBindingOption(ControlAction.Key(ALT_L, "ALT"), KeyCategory.SYSTEM, "ALT", "alt_l"),
        KeyBindingOption(ControlAction.Key(SPACE, "SPACE"), KeyCategory.SYSTEM, "SPACE", "spasi jump lompat"),
        KeyBindingOption(ControlAction.Key(RETURN, "ENTER"), KeyCategory.SYSTEM, "ENTER", "return kirim"),
        KeyBindingOption(ControlAction.Key(BACKSPACE, "BACKSPACE"), KeyCategory.SYSTEM, "BKSP", "backspace hapus"),
        KeyBindingOption(ControlAction.Key(DELETE, "DELETE"), KeyCategory.SYSTEM, "DEL", "delete hapus"),
        KeyBindingOption(ControlAction.Key(INSERT, "INSERT"), KeyCategory.SYSTEM, "INS", "insert sisip"),
        KeyBindingOption(ControlAction.Key(HOME, "HOME"), KeyCategory.SYSTEM, "HOME", "home awal"),
        KeyBindingOption(ControlAction.Key(END, "END"), KeyCategory.SYSTEM, "END", "end akhir"),
        KeyBindingOption(ControlAction.Key(PAGE_UP, "PGUP"), KeyCategory.SYSTEM, "PGUP", "page up halaman atas"),
        KeyBindingOption(ControlAction.Key(PAGE_DOWN, "PGDN"), KeyCategory.SYSTEM, "PGDN", "page down halaman bawah"),
        KeyBindingOption(ControlAction.Key(UP, "UP"), KeyCategory.SYSTEM, "UP", "panah atas arrow up"),
        KeyBindingOption(ControlAction.Key(DOWN, "DOWN"), KeyCategory.SYSTEM, "DOWN", "panah bawah arrow down"),
        KeyBindingOption(ControlAction.Key(LEFT, "LEFT"), KeyCategory.SYSTEM, "LEFT", "panah kiri arrow left"),
        KeyBindingOption(ControlAction.Key(RIGHT, "RIGHT"), KeyCategory.SYSTEM, "RIGHT", "panah kanan arrow right"),
        KeyBindingOption(ControlAction.Key('/'.code, "/"), KeyCategory.SYSTEM, "/", "slash garis miring chat"),
        KeyBindingOption(ControlAction.Key('~'.code, "~"), KeyCategory.SYSTEM, "~", "tilde konsol"),
        KeyBindingOption(ControlAction.Key('-'.code, "-"), KeyCategory.SYSTEM, "-", "minus kurang"),
        KeyBindingOption(ControlAction.Key('='.code, "="), KeyCategory.SYSTEM, "=", "equals sama dengan"),
        KeyBindingOption(ControlAction.Key('['.code, "["), KeyCategory.SYSTEM, "[", "bracket kurung siku kiri"),
        KeyBindingOption(ControlAction.Key(']'.code, "]"), KeyCategory.SYSTEM, "]", "bracket kurung siku kanan")
    )

    private val mouseOptions: List<KeyBindingOption> = listOf(
        KeyBindingOption(ControlAction.Mouse(MOUSE_LMB, "LMB"), KeyCategory.MOUSE, "LMB", "klik kiri left click hit"),
        KeyBindingOption(ControlAction.Mouse(MOUSE_RMB, "RMB"), KeyCategory.MOUSE, "RMB", "klik kanan right click use"),
        KeyBindingOption(ControlAction.Mouse(MOUSE_MMB, "MMB"), KeyCategory.MOUSE, "MMB", "klik tengah middle click"),
        KeyBindingOption(ControlAction.Mouse(MOUSE_SCROLL_UP, "Scroll Up"), KeyCategory.MOUSE, "SCR↑", "scroll up gulir atas wheel"),
        KeyBindingOption(ControlAction.Mouse(MOUSE_SCROLL_DOWN, "Scroll Down"), KeyCategory.MOUSE, "SCR↓", "scroll down gulir bawah wheel")
    )

    val catalog: List<KeyBindingOption> =
        functionOptions + letterOptions + numberOptions + systemOptions + mouseOptions

    val mappableActions: List<ControlAction> = catalog.map { it.action }

    fun filterCatalog(category: KeyCategory?, query: String): List<KeyBindingOption> {
        val trimmed = query.trim()
        val base = if (category == null) catalog else catalog.filter { it.category == category }
        if (trimmed.isEmpty()) return base
        return base.filter { option ->
            option.action.label.contains(trimmed, ignoreCase = true) ||
                option.defaultLabel.contains(trimmed, ignoreCase = true) ||
                option.searchTerms.contains(trimmed, ignoreCase = true)
        }
    }
}
