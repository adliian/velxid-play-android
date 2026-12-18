package id.web.velxid.play.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class GameType(val displayName: String, val shortTag: String) {
    MINECRAFT("Minecraft", "MC"),
    ROBLOX("Roblox", "RBX")
}

@Serializable
enum class QualityPreset(
    val label: String,
    val qualityLevel: Int,
    val compressLevel: Int
) {
    FAST("Cepat", qualityLevel = 2, compressLevel = 0),
    BALANCED("Seimbang", qualityLevel = 5, compressLevel = 1),
    SHARP("Jernih", qualityLevel = 8, compressLevel = 2)
}

@Serializable
enum class DisplayMode(val label: String) {
    FIT("Fit 16:9"),
    STRETCH("Penuh")
}

enum class TouchMode {
    AUTO,
    CURSOR
}

@Serializable
enum class ControlKind {
    BUTTON,
    JOYSTICK
}

@Serializable
sealed class ControlAction {
    abstract val label: String

    @Serializable
    @SerialName("key")
    data class Key(val keysym: Int, override val label: String) : ControlAction()

    @Serializable
    @SerialName("mouse")
    data class Mouse(val buttonMask: Int, override val label: String) : ControlAction()

    @Serializable
    @SerialName("wasd")
    data object WasdJoystick : ControlAction() {
        override val label: String = "WASD"
    }
}

@Serializable
data class ControlItem(
    val id: String,
    val label: String,
    val kind: ControlKind = ControlKind.BUTTON,
    val x: Float,
    val y: Float,
    val scale: Float = 1.0f,
    val alpha: Float = 0.72f,
    val visible: Boolean = true,
    val latch: Boolean = false,
    val widthDp: Float = 52f,
    val heightDp: Float = 48f,
    val action: ControlAction,
    val isCustom: Boolean = false
)

@Serializable
data class ServerProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val host: String,
    val username: String = "",
    val password: String = "",
    val game: GameType = GameType.MINECRAFT,
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class AppSettings(
    val defaultQuality: QualityPreset = QualityPreset.BALANCED,
    val displayMode: DisplayMode = DisplayMode.FIT,
    val joystickDeadzone: Float = 0.18f,
    val hapticFeedback: Boolean = true,
    val invertY: Boolean = false,
    val keepScreenAwake: Boolean = true,
    val minecraftSensitivity: Float = 3.0f,
    val robloxSensitivity: Float = 3.0f
) {
    fun sensitivityFor(game: GameType): Float = when (game) {
        GameType.MINECRAFT -> minecraftSensitivity
        GameType.ROBLOX -> robloxSensitivity
    }

    fun withSensitivity(game: GameType, value: Float): AppSettings {
        val clamped = value.coerceIn(0.5f, 12.0f)
        return when (game) {
            GameType.MINECRAFT -> copy(minecraftSensitivity = clamped)
            GameType.ROBLOX -> copy(robloxSensitivity = clamped)
        }
    }
}

data class SessionConfig(
    val host: String,
    val username: String,
    val password: String,
    val game: GameType,
    val title: String
)

@Serializable
data class ExportedLayout(
    val version: Int = 1,
    val game: GameType,
    val controls: List<ControlItem>
)
