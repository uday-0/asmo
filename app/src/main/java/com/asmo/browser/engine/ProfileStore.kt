package com.asmo.browser.engine

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class ProfileStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadProfiles(): List<BrowserProfile> {
        val raw = prefs.getString(KEY_PROFILES_JSON, null)
        if (raw.isNullOrBlank()) {
            return listOf(BrowserProfile.DEFAULT_PROFILE)
        }

        val parsed = runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id", "").trim()
                    val name = obj.optString("name", "").trim()
                    if (id.isEmpty() || name.isEmpty()) continue
                    val isDefault = id == BrowserProfile.DEFAULT_PROFILE_ID
                    add(
                        BrowserProfile(
                            id = id,
                            name = name,
                            iconKey = ProfileIconKey.fromWireKey(obj.optString("iconKey")),
                            accentTint = obj.optLong("accentTint", BrowserProfile.DEFAULT_PROFILE.accentTint),
                            isDefault = isDefault,
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())

        val hasDefault = parsed.any { it.id == BrowserProfile.DEFAULT_PROFILE_ID }
        return if (hasDefault) {
            parsed
        } else {
            listOf(BrowserProfile.DEFAULT_PROFILE) + parsed
        }
    }

    fun loadActiveProfileId(profiles: List<BrowserProfile>): String {
        val stored = prefs.getString(KEY_ACTIVE_PROFILE_ID, BrowserProfile.DEFAULT_PROFILE_ID)
        return if (profiles.any { it.id == stored }) {
            stored!!
        } else {
            BrowserProfile.DEFAULT_PROFILE_ID
        }
    }

    fun saveProfiles(profiles: List<BrowserProfile>) {
        val array = JSONArray()
        profiles.forEach { profile ->
            array.put(
                JSONObject().apply {
                    put("id", profile.id)
                    put("name", profile.name)
                    put("iconKey", profile.iconKey.wireKey)
                    put("accentTint", profile.accentTint)
                },
            )
        }
        prefs.edit().putString(KEY_PROFILES_JSON, array.toString()).apply()
    }

    fun saveActiveProfileId(profileId: String) {
        prefs.edit().putString(KEY_ACTIVE_PROFILE_ID, profileId).apply()
    }

    private companion object {
        const val PREFS_NAME = "asmo_profiles_prefs"
        const val KEY_PROFILES_JSON = "profiles_json"
        const val KEY_ACTIVE_PROFILE_ID = "active_profile_id"
    }
}
