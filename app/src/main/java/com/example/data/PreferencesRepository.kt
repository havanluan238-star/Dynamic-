package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.CutoutAnchor
import com.example.model.DefaultCatalog
import com.example.model.FavoriteContact
import com.example.model.IdleStyle
import com.example.model.IslandAccent
import com.example.model.IslandPreferences
import com.example.model.MotionStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.orbitDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "orbit_island_prefs"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val OFFSET_X = floatPreferencesKey("offset_x_dp")
        val OFFSET_Y = floatPreferencesKey("offset_y_dp")
        val PILL_HEIGHT = floatPreferencesKey("pill_height_dp")
        val WIDTH_SCALE = floatPreferencesKey("width_scale")
        val ACCENT = stringPreferencesKey("accent")
        val IDLE_STYLE = stringPreferencesKey("idle_style")
        val ANCHOR = stringPreferencesKey("anchor")
        val MOTION_STYLE = stringPreferencesKey("motion_style")
        val GLOW_HALO = booleanPreferencesKey("glow_halo")
        val USE_24H = booleanPreferencesKey("use_24h")
        val SHOW_SECONDS = booleanPreferencesKey("show_seconds")
        val HAPTICS = booleanPreferencesKey("haptics")
        val SYNC_NOTIFS = booleanPreferencesKey("sync_notifs")
        val SYNC_EXTERNAL = booleanPreferencesKey("sync_external_apps")
        val FAVORITES_JSON = stringPreferencesKey("favorites_json")
    }

    val preferencesFlow: Flow<IslandPreferences> = context.orbitDataStore.data.map { prefs ->
        IslandPreferences(
            offsetXDp = prefs[Keys.OFFSET_X] ?: 0f,
            offsetYDp = prefs[Keys.OFFSET_Y] ?: 0f,
            pillHeightDp = prefs[Keys.PILL_HEIGHT] ?: 36f,
            widthScale = prefs[Keys.WIDTH_SCALE] ?: 1.0f,
            accent = prefs[Keys.ACCENT]?.let { runCatching { IslandAccent.valueOf(it) }.getOrNull() }
                ?: IslandAccent.CYAN,
            idleStyle = prefs[Keys.IDLE_STYLE]?.let { runCatching { IdleStyle.valueOf(it) }.getOrNull() }
                ?: IdleStyle.CLOCK_PILL,
            anchor = prefs[Keys.ANCHOR]?.let { runCatching { CutoutAnchor.valueOf(it) }.getOrNull() }
                ?: CutoutAnchor.AUTO,
            motionStyle = prefs[Keys.MOTION_STYLE]?.let { runCatching { MotionStyle.valueOf(it) }.getOrNull() }
                ?: MotionStyle.PLAYFUL,
            glowHaloEnabled = prefs[Keys.GLOW_HALO] ?: true,
            use24HourClock = prefs[Keys.USE_24H] ?: false,
            showSeconds = prefs[Keys.SHOW_SECONDS] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            syncNotifications = prefs[Keys.SYNC_NOTIFS] ?: true,
            syncExternalApps = prefs[Keys.SYNC_EXTERNAL] ?: true,
        )
    }

    val favoritesFlow: Flow<List<FavoriteContact>> = context.orbitDataStore.data.map { prefs ->
        val raw = prefs[Keys.FAVORITES_JSON] ?: return@map DefaultCatalog.defaultContacts
        decodeFavorites(raw).ifEmpty { DefaultCatalog.defaultContacts }
    }

    suspend fun savePreferences(value: IslandPreferences) {
        context.orbitDataStore.edit { prefs ->
            prefs[Keys.OFFSET_X] = value.offsetXDp
            prefs[Keys.OFFSET_Y] = value.offsetYDp
            prefs[Keys.PILL_HEIGHT] = value.pillHeightDp
            prefs[Keys.WIDTH_SCALE] = value.widthScale
            prefs[Keys.ACCENT] = value.accent.name
            prefs[Keys.IDLE_STYLE] = value.idleStyle.name
            prefs[Keys.ANCHOR] = value.anchor.name
            prefs[Keys.MOTION_STYLE] = value.motionStyle.name
            prefs[Keys.GLOW_HALO] = value.glowHaloEnabled
            prefs[Keys.USE_24H] = value.use24HourClock
            prefs[Keys.SHOW_SECONDS] = value.showSeconds
            prefs[Keys.HAPTICS] = value.hapticsEnabled
            prefs[Keys.SYNC_NOTIFS] = value.syncNotifications
            prefs[Keys.SYNC_EXTERNAL] = value.syncExternalApps
        }
    }

    suspend fun resetPreferences() {
        savePreferences(IslandPreferences())
    }

    suspend fun saveFavorites(contacts: List<FavoriteContact>) {
        context.orbitDataStore.edit { prefs ->
            prefs[Keys.FAVORITES_JSON] = encodeFavorites(contacts)
        }
    }

    private fun encodeFavorites(contacts: List<FavoriteContact>): String {
        val array = JSONArray()
        contacts.forEach { contact ->
            val obj = JSONObject()
                .put("id", contact.id)
                .put("name", contact.name)
                .put("phoneNumber", contact.phoneNumber)
                .put("roleLabel", contact.roleLabel)
                .put("hasDefaultAvatar", contact.avatarRes != null)
                .put("avatarUri", contact.avatarUri ?: "")
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodeFavorites(raw: String): List<FavoriteContact> {
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val uri = obj.optString("avatarUri").takeIf { it.isNotBlank() }
                    val defaultRes = if (obj.optBoolean("hasDefaultAvatar", false)) {
                        com.example.R.drawable.img_contact_avatar
                    } else null
                    add(
                        FavoriteContact(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            phoneNumber = obj.getString("phoneNumber"),
                            roleLabel = obj.optString("roleLabel", "Favorite"),
                            avatarRes = defaultRes,
                            avatarUri = uri,
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
