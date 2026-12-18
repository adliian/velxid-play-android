package id.web.velxid.play.data

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultLayoutsTest {

    @Test
    fun minecraftHotbarSitsInUpperCenterBand() {
        val controls = DefaultLayouts.forGame(GameType.MINECRAFT).associateBy { it.id }

        for (i in 1..9) {
            val slot = controls.getValue("mc_slot_$i")
            val expectedX = 0.24f + (i - 1) * 0.065f
            assertEquals(expectedX, slot.x, 0.0005f)
            assertEquals(0.18f, slot.y, 0.0005f)
            assertEquals(0.80f, slot.scale, 0.0005f)
        }
        assertEquals(0.76f, controls.getValue("mc_slot_9").x, 0.0005f)
    }

    @Test
    fun minecraftCoreControlsStayClearOfInventoryAndHotbar() {
        val controls = DefaultLayouts.forGame(GameType.MINECRAFT).associateBy { it.id }

        assertEquals(0.06f, controls.getValue("mc_esc").x, 0.0005f)
        assertEquals(0.18f, controls.getValue("mc_esc").y, 0.0005f)
        assertEquals(0.14f, controls.getValue("mc_f5").x, 0.0005f)
        assertEquals(0.18f, controls.getValue("mc_f5").y, 0.0005f)
        assertEquals(0.86f, controls.getValue("mc_inv").x, 0.0005f)
        assertEquals(0.18f, controls.getValue("mc_inv").y, 0.0005f)
        assertEquals(0.94f, controls.getValue("mc_q").x, 0.0005f)
        assertEquals(0.18f, controls.getValue("mc_q").y, 0.0005f)
        assertEquals(0.07f, controls.getValue("mc_sprint").x, 0.0005f)
        assertEquals(0.44f, controls.getValue("mc_sprint").y, 0.0005f)
        assertEquals(0.16f, controls.getValue("mc_shift").x, 0.0005f)
        assertEquals(0.44f, controls.getValue("mc_shift").y, 0.0005f)
        assertEquals(0.12f, controls.getValue("mc_joy").x, 0.0005f)
        assertEquals(0.74f, controls.getValue("mc_joy").y, 0.0005f)
        assertEquals(0.82f, controls.getValue("mc_hit").x, 0.0005f)
        assertEquals(0.52f, controls.getValue("mc_hit").y, 0.0005f)
        assertEquals(0.92f, controls.getValue("mc_use").x, 0.0005f)
        assertEquals(0.52f, controls.getValue("mc_use").y, 0.0005f)
        assertEquals(0.88f, controls.getValue("mc_jump").x, 0.0005f)
        assertEquals(0.78f, controls.getValue("mc_jump").y, 0.0005f)
    }

    @Test
    fun detectsLegacyBottomHotbarOnlyOnOldSchemaVersion() {
        val current = DefaultLayouts.forGame(GameType.MINECRAFT)
        assertFalse(DefaultLayouts.isLegacyMinecraftLayout(current, storedVersion = 1))

        val legacy = current.map { item ->
            if (item.id.startsWith("mc_slot_")) item.copy(y = 0.91f) else item
        }
        assertTrue(DefaultLayouts.isLegacyMinecraftLayout(legacy, storedVersion = 1))
        assertFalse(
            DefaultLayouts.isLegacyMinecraftLayout(
                legacy,
                storedVersion = DefaultLayouts.LAYOUT_SCHEMA_VERSION
            )
        )
    }

    @Test
    fun exportedLayoutV1RemainsDeserializable() {
        val v1Json = """
            {
              "version": 1,
              "game": "MINECRAFT",
              "controls": [
                {
                  "id": "mc_slot_1",
                  "label": "1",
                  "kind": "BUTTON",
                  "x": 0.28,
                  "y": 0.91,
                  "scale": 1.0,
                  "alpha": 0.65,
                  "visible": true,
                  "latch": false,
                  "widthDp": 36.0,
                  "heightDp": 34.0,
                  "action": {
                    "type": "key",
                    "keysym": 49,
                    "label": "1"
                  }
                }
              ]
            }
        """.trimIndent()

        val json = Json { ignoreUnknownKeys = true }
        val parsed = json.decodeFromString<ExportedLayout>(v1Json)
        assertEquals(1, parsed.version)
        assertEquals(GameType.MINECRAFT, parsed.game)
        assertEquals(1, parsed.controls.size)
        assertEquals("mc_slot_1", parsed.controls.first().id)
    }
}
