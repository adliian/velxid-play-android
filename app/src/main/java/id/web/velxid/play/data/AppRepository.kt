package id.web.velxid.play.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException

private val Context.velxidDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "velxid_play_prefs"
)

class AppRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = true
        prettyPrint = true
    }

    private object Keys {
        val PROFILES = stringPreferencesKey("server_profiles_json")
        val SETTINGS = stringPreferencesKey("app_settings_json")
        val LAYOUT_MC = stringPreferencesKey("layout_minecraft_json")
        val LAYOUT_MC_VERSION = intPreferencesKey("layout_minecraft_version")
        val LAYOUT_RBX = stringPreferencesKey("layout_roblox_json")
    }

    private val safePrefs: Flow<Preferences> = context.velxidDataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }

    val profiles: Flow<List<ServerProfile>> = safePrefs.map { prefs ->
        val raw = prefs[Keys.PROFILES] ?: return@map emptyList()
        runCatching { json.decodeFromString<List<ServerProfile>>(raw) }
            .getOrDefault(emptyList())
            .sortedByDescending { it.updatedAt }
    }

    val settings: Flow<AppSettings> = safePrefs.map { prefs ->
        val raw = prefs[Keys.SETTINGS] ?: return@map AppSettings()
        runCatching { json.decodeFromString<AppSettings>(raw) }
            .getOrDefault(AppSettings())
    }

    fun layoutFor(game: GameType): Flow<List<ControlItem>> = safePrefs.map { prefs ->
        val key = layoutKey(game)
        val raw = prefs[key] ?: return@map DefaultLayouts.forGame(game)
        val parsed = runCatching { json.decodeFromString<List<ControlItem>>(raw) }
            .getOrNull()
            ?.takeIf { it.isNotEmpty() }
            ?: return@map DefaultLayouts.forGame(game)

        if (game == GameType.MINECRAFT) {
            val storedVersion = prefs[Keys.LAYOUT_MC_VERSION] ?: 1
            if (DefaultLayouts.isLegacyMinecraftLayout(parsed, storedVersion)) {
                return@map DefaultLayouts.forGame(GameType.MINECRAFT)
            }
        }
        parsed
    }

    suspend fun upsertProfile(profile: ServerProfile) {
        context.velxidDataStore.edit { prefs ->
            val current = prefs[Keys.PROFILES]
                ?.let { runCatching { json.decodeFromString<List<ServerProfile>>(it) }.getOrNull() }
                .orEmpty()
                .toMutableList()
            val idx = current.indexOfFirst { it.id == profile.id }
            val updated = profile.copy(updatedAt = System.currentTimeMillis())
            if (idx >= 0) current[idx] = updated else current.add(0, updated)
            prefs[Keys.PROFILES] = json.encodeToString(current)
        }
    }

    suspend fun deleteProfile(profileId: String) {
        context.velxidDataStore.edit { prefs ->
            val current = prefs[Keys.PROFILES]
                ?.let { runCatching { json.decodeFromString<List<ServerProfile>>(it) }.getOrNull() }
                .orEmpty()
                .filterNot { it.id == profileId }
            prefs[Keys.PROFILES] = json.encodeToString(current)
        }
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        context.velxidDataStore.edit { prefs ->
            val current = prefs[Keys.SETTINGS]
                ?.let { runCatching { json.decodeFromString<AppSettings>(it) }.getOrNull() }
                ?: AppSettings()
            prefs[Keys.SETTINGS] = json.encodeToString(transform(current))
        }
    }

    suspend fun saveLayout(game: GameType, controls: List<ControlItem>) {
        context.velxidDataStore.edit { prefs ->
            prefs[layoutKey(game)] = json.encodeToString(controls)
            if (game == GameType.MINECRAFT) {
                prefs[Keys.LAYOUT_MC_VERSION] = DefaultLayouts.LAYOUT_SCHEMA_VERSION
            }
        }
    }

    suspend fun resetLayout(game: GameType) {
        context.velxidDataStore.edit { prefs ->
            prefs.remove(layoutKey(game))
            if (game == GameType.MINECRAFT) {
                prefs[Keys.LAYOUT_MC_VERSION] = DefaultLayouts.LAYOUT_SCHEMA_VERSION
            }
        }
    }

    fun exportLayoutJson(game: GameType, controls: List<ControlItem>): String {
        return json.encodeToString(ExportedLayout(game = game, controls = controls))
    }

    fun importLayoutJson(raw: String): Result<ExportedLayout> = runCatching {
        val parsed = json.decodeFromString<ExportedLayout>(raw.trim())
        require(parsed.controls.isNotEmpty()) { "Daftar kontrol kosong" }
        parsed
    }

    private fun layoutKey(game: GameType) = when (game) {
        GameType.MINECRAFT -> Keys.LAYOUT_MC
        GameType.ROBLOX -> Keys.LAYOUT_RBX
    }
}
