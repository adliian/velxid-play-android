package id.web.velxid.play.data

import java.util.UUID
import kotlin.math.abs

object DefaultLayouts {

    const val LAYOUT_SCHEMA_VERSION = 2

    private val LEGACY_HOTBAR_IDS = setOf(
        "mc_slot_4", "mc_slot_5", "mc_slot_6", "mc_slot_7", "mc_slot_8", "mc_slot_9"
    )

    fun isLegacyMinecraftLayout(controls: List<ControlItem>, storedVersion: Int): Boolean {
        if (storedVersion >= LAYOUT_SCHEMA_VERSION) return false
        val bottomCount = controls.count { item ->
            item.id in LEGACY_HOTBAR_IDS && item.y >= 0.85f
        }
        return bottomCount >= 3
    }

    fun forGame(game: GameType): List<ControlItem> = when (game) {
        GameType.MINECRAFT -> minecraft()
        GameType.ROBLOX -> roblox()
    }

    fun createCustomButton(
        existing: List<ControlItem>,
        action: ControlAction,
        rawLabel: String,
        latch: Boolean = false,
        id: String? = null
    ): ControlItem {
        val existingIds = existing.mapTo(HashSet()) { it.id }
        var resolvedId = id?.takeIf { it.isNotBlank() && it !in existingIds }
        while (resolvedId == null) {
            val candidate = "custom_${UUID.randomUUID().toString().take(8)}"
            if (candidate !in existingIds) {
                resolvedId = candidate
            }
        }
        val cleanLabel = rawLabel.trim().ifEmpty { action.label }.take(12)
        val widthDp = when {
            cleanLabel.length <= 2 -> 48f
            cleanLabel.length <= 4 -> 54f
            cleanLabel.length <= 6 -> 62f
            else -> 74f
        }
        val (safeX, safeY) = findSafeCenterPosition(existing)
        return ControlItem(
            id = resolvedId,
            label = cleanLabel,
            kind = ControlKind.BUTTON,
            x = safeX,
            y = safeY,
            scale = 1.0f,
            alpha = 0.78f,
            visible = true,
            latch = latch,
            widthDp = widthDp,
            heightDp = 42f,
            action = action,
            isCustom = true
        )
    }

    fun addCustomControl(controls: List<ControlItem>, item: ControlItem): List<ControlItem> {
        if (controls.any { it.id == item.id }) {
            return controls.map { if (it.id == item.id) item else it }
        }
        return controls + item
    }

    fun removeControl(controls: List<ControlItem>, id: String): List<ControlItem> {
        return controls.filterNot { it.id == id }
    }

    private fun findSafeCenterPosition(existing: List<ControlItem>): Pair<Float, Float> {
        val candidates = listOf(
            0.50f to 0.50f,
            0.42f to 0.50f,
            0.58f to 0.50f,
            0.50f to 0.40f,
            0.50f to 0.60f,
            0.34f to 0.50f,
            0.66f to 0.50f,
            0.42f to 0.40f,
            0.58f to 0.40f,
            0.42f to 0.60f,
            0.58f to 0.60f,
            0.50f to 0.30f,
            0.50f to 0.70f,
            0.34f to 0.40f,
            0.66f to 0.40f,
            0.34f to 0.60f,
            0.66f to 0.60f
        )
        for ((cx, cy) in candidates) {
            val occupied = existing.any { item ->
                abs(item.x - cx) < 0.055f && abs(item.y - cy) < 0.08f
            }
            if (!occupied) return cx to cy
        }
        val offset = ((existing.size % 5) - 2) * 0.03f
        return (0.50f + offset).coerceIn(0.20f, 0.80f) to 0.50f
    }

    private fun minecraft(): List<ControlItem> {
        val items = mutableListOf(
            ControlItem(
                id = "mc_joy",
                label = "WASD",
                kind = ControlKind.JOYSTICK,
                x = 0.12f,
                y = 0.74f,
                widthDp = 128f,
                heightDp = 128f,
                alpha = 0.72f,
                action = ControlAction.WasdJoystick
            ),
            ControlItem(
                id = "mc_esc",
                label = "ESC",
                x = 0.06f,
                y = 0.18f,
                widthDp = 50f,
                heightDp = 36f,
                action = ControlAction.Key(X11Keysyms.ESCAPE, "ESC")
            ),
            ControlItem(
                id = "mc_f5",
                label = "F5",
                x = 0.14f,
                y = 0.18f,
                widthDp = 44f,
                heightDp = 36f,
                action = ControlAction.Key(X11Keysyms.F5, "F5")
            ),
            ControlItem(
                id = "mc_sprint",
                label = "SPRINT",
                x = 0.07f,
                y = 0.44f,
                widthDp = 64f,
                heightDp = 38f,
                latch = true,
                action = ControlAction.Key(X11Keysyms.CONTROL_L, "CTRL")
            ),
            ControlItem(
                id = "mc_shift",
                label = "SHIFT",
                x = 0.16f,
                y = 0.44f,
                widthDp = 58f,
                heightDp = 38f,
                latch = true,
                action = ControlAction.Key(X11Keysyms.SHIFT_L, "SHIFT")
            ),
            ControlItem(
                id = "mc_inv",
                label = "INV",
                x = 0.86f,
                y = 0.18f,
                widthDp = 50f,
                heightDp = 36f,
                action = ControlAction.Key('e'.code, "E")
            ),
            ControlItem(
                id = "mc_q",
                label = "Q",
                x = 0.94f,
                y = 0.18f,
                widthDp = 44f,
                heightDp = 36f,
                action = ControlAction.Key('q'.code, "Q")
            ),
            ControlItem(
                id = "mc_hit",
                label = "HIT",
                x = 0.82f,
                y = 0.52f,
                widthDp = 62f,
                heightDp = 54f,
                action = ControlAction.Mouse(X11Keysyms.MOUSE_LMB, "LMB")
            ),
            ControlItem(
                id = "mc_use",
                label = "USE",
                x = 0.92f,
                y = 0.52f,
                widthDp = 62f,
                heightDp = 54f,
                action = ControlAction.Mouse(X11Keysyms.MOUSE_RMB, "RMB")
            ),
            ControlItem(
                id = "mc_jump",
                label = "JUMP",
                x = 0.88f,
                y = 0.78f,
                widthDp = 82f,
                heightDp = 56f,
                action = ControlAction.Key(X11Keysyms.SPACE, "SPACE")
            )
        )

        val startX = 0.24f
        val stepX = 0.065f
        for (i in 1..9) {
            items.add(
                ControlItem(
                    id = "mc_slot_$i",
                    label = i.toString(),
                    x = startX + (i - 1) * stepX,
                    y = 0.18f,
                    scale = 0.80f,
                    widthDp = 36f,
                    heightDp = 34f,
                    alpha = 0.68f,
                    action = ControlAction.Key(('0'.code + i), i.toString())
                )
            )
        }
        return items
    }

    private fun roblox(): List<ControlItem> = listOf(
        ControlItem(
            id = "rbx_joy",
            label = "WASD",
            kind = ControlKind.JOYSTICK,
            x = 0.13f,
            y = 0.72f,
            widthDp = 128f,
            heightDp = 128f,
            alpha = 0.72f,
            action = ControlAction.WasdJoystick
        ),
        ControlItem(
            id = "rbx_esc",
            label = "ESC",
            x = 0.055f,
            y = 0.16f,
            widthDp = 50f,
            heightDp = 36f,
            action = ControlAction.Key(X11Keysyms.ESCAPE, "ESC")
        ),
        ControlItem(
            id = "rbx_tab",
            label = "TAB",
            x = 0.125f,
            y = 0.16f,
            widthDp = 48f,
            heightDp = 36f,
            action = ControlAction.Key(X11Keysyms.TAB, "TAB")
        ),
        ControlItem(
            id = "rbx_chat",
            label = "CHAT /",
            x = 0.205f,
            y = 0.16f,
            widthDp = 64f,
            heightDp = 36f,
            action = ControlAction.Key('/'.code, "/")
        ),
        ControlItem(
            id = "rbx_shift",
            label = "SHIFT",
            x = 0.09f,
            y = 0.44f,
            widthDp = 62f,
            heightDp = 38f,
            latch = true,
            action = ControlAction.Key(X11Keysyms.SHIFT_L, "SHIFT")
        ),
        ControlItem(
            id = "rbx_zoom_in",
            label = "Z+",
            x = 0.87f,
            y = 0.18f,
            widthDp = 46f,
            heightDp = 36f,
            action = ControlAction.Key('i'.code, "I")
        ),
        ControlItem(
            id = "rbx_zoom_out",
            label = "Z-",
            x = 0.94f,
            y = 0.18f,
            widthDp = 46f,
            heightDp = 36f,
            action = ControlAction.Key('o'.code, "O")
        ),
        ControlItem(
            id = "rbx_e",
            label = "E",
            x = 0.92f,
            y = 0.36f,
            widthDp = 48f,
            heightDp = 40f,
            action = ControlAction.Key('e'.code, "E")
        ),
        ControlItem(
            id = "rbx_tap",
            label = "TAP",
            x = 0.81f,
            y = 0.57f,
            widthDp = 60f,
            heightDp = 50f,
            action = ControlAction.Mouse(X11Keysyms.MOUSE_LMB, "LMB")
        ),
        ControlItem(
            id = "rbx_rmb",
            label = "RMB",
            x = 0.91f,
            y = 0.57f,
            widthDp = 60f,
            heightDp = 50f,
            action = ControlAction.Mouse(X11Keysyms.MOUSE_RMB, "RMB")
        ),
        ControlItem(
            id = "rbx_jump",
            label = "JUMP",
            x = 0.88f,
            y = 0.78f,
            widthDp = 82f,
            heightDp = 56f,
            action = ControlAction.Key(X11Keysyms.SPACE, "SPACE")
        ),
        ControlItem(
            id = "rbx_slot_1",
            label = "1",
            x = 0.43f,
            y = 0.90f,
            widthDp = 42f,
            heightDp = 36f,
            alpha = 0.65f,
            action = ControlAction.Key('1'.code, "1")
        ),
        ControlItem(
            id = "rbx_slot_2",
            label = "2",
            x = 0.50f,
            y = 0.90f,
            widthDp = 42f,
            heightDp = 36f,
            alpha = 0.65f,
            action = ControlAction.Key('2'.code, "2")
        ),
        ControlItem(
            id = "rbx_slot_3",
            label = "3",
            x = 0.57f,
            y = 0.90f,
            widthDp = 42f,
            heightDp = 36f,
            alpha = 0.65f,
            action = ControlAction.Key('3'.code, "3")
        )
    )
}
