package id.web.velxid.play.data

object X11Keysyms {
    const val BACKSPACE = 0xFF08
    const val TAB = 0xFF09
    const val RETURN = 0xFF0D
    const val ESCAPE = 0xFF1B
    const val SPACE = 0x0020

    const val LEFT = 0xFF51
    const val UP = 0xFF52
    const val RIGHT = 0xFF53
    const val DOWN = 0xFF54

    const val F1 = 0xFFBE
    const val F2 = 0xFFBF
    const val F3 = 0xFFC0
    const val F5 = 0xFFC2
    const val F11 = 0xFFC8

    const val SHIFT_L = 0xFFE1
    const val CONTROL_L = 0xFFE3
    const val ALT_L = 0xFFE9

    const val MOUSE_LMB = 1
    const val MOUSE_MMB = 2
    const val MOUSE_RMB = 4

    fun fromChar(ch: Char): Int = when (ch) {
        '\n', '\r' -> RETURN
        '\t' -> TAB
        '\b' -> BACKSPACE
        in ' '..'~' -> ch.code
        else -> 0x01000000 or ch.code
    }

    val mappableActions: List<ControlAction> = listOf(
        ControlAction.Mouse(MOUSE_LMB, "LMB"),
        ControlAction.Mouse(MOUSE_RMB, "RMB"),
        ControlAction.Mouse(MOUSE_MMB, "MMB"),
        ControlAction.Key(SPACE, "SPACE"),
        ControlAction.Key(ESCAPE, "ESC"),
        ControlAction.Key(SHIFT_L, "SHIFT"),
        ControlAction.Key(CONTROL_L, "CTRL"),
        ControlAction.Key(ALT_L, "ALT"),
        ControlAction.Key(TAB, "TAB"),
        ControlAction.Key(RETURN, "ENTER"),
        ControlAction.Key(F1, "F1"),
        ControlAction.Key(F2, "F2"),
        ControlAction.Key(F3, "F3"),
        ControlAction.Key(F5, "F5"),
        ControlAction.Key('e'.code, "E"),
        ControlAction.Key('q'.code, "Q"),
        ControlAction.Key('f'.code, "F"),
        ControlAction.Key('r'.code, "R"),
        ControlAction.Key('c'.code, "C"),
        ControlAction.Key('t'.code, "T"),
        ControlAction.Key('i'.code, "I"),
        ControlAction.Key('o'.code, "O"),
        ControlAction.Key('g'.code, "G"),
        ControlAction.Key('x'.code, "X"),
        ControlAction.Key('z'.code, "Z"),
        ControlAction.Key('/'.code, "/"),
        ControlAction.Key('1'.code, "1"),
        ControlAction.Key('2'.code, "2"),
        ControlAction.Key('3'.code, "3"),
        ControlAction.Key('4'.code, "4"),
        ControlAction.Key('5'.code, "5"),
        ControlAction.Key('6'.code, "6"),
        ControlAction.Key('7'.code, "7"),
        ControlAction.Key('8'.code, "8"),
        ControlAction.Key('9'.code, "9"),
        ControlAction.Key(UP, "UP"),
        ControlAction.Key(DOWN, "DOWN"),
        ControlAction.Key(LEFT, "LEFT"),
        ControlAction.Key(RIGHT, "RIGHT")
    )
}
