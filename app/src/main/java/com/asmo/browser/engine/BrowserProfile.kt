package com.asmo.browser.engine

enum class ProfileIconKey(
    val wireKey: String,
    val label: String,
) {
    PERSON("person", "Person"),
    BRIEFCASE("briefcase", "Work"),
    GRAD_CAP("grad_cap", "Study"),
    GLOBE("globe", "Globe"),
    ROCKET("rocket", "Rocket"),
    STAR("star", "Star"),
    SPARKLES("sparkles", "Sparkles"),
    GAMEPAD("gamepad", "Games"),
    CODE("code", "Code"),
    HEART("heart", "Heart"),
    ;

    companion object {
        fun fromWireKey(key: String?): ProfileIconKey {
            val normalized = key?.trim()?.lowercase()
            return entries.firstOrNull { it.wireKey == normalized }
                ?: when (normalized) {
                    "circle" -> PERSON
                    "square" -> BRIEFCASE
                    "ring", "book" -> GRAD_CAP
                    "diamond" -> GLOBE
                    "triangle" -> ROCKET
                    "orbit" -> STAR
                    "hexagon", "building" -> SPARKLES
                    "phone" -> GAMEPAD
                    "cross" -> CODE
                    else -> PERSON
                }
        }
    }
}

data class BrowserProfile(
    val id: String,
    val name: String,
    val iconKey: ProfileIconKey,
    val accentTint: Long,
    val isDefault: Boolean = false,
) {
    companion object {
        const val DEFAULT_PROFILE_ID = "personal"

        val DEFAULT_PROFILE = BrowserProfile(
            id = DEFAULT_PROFILE_ID,
            name = "Personal",
            iconKey = ProfileIconKey.PERSON,
            accentTint = 0xFF3A414FL,
            isDefault = true,
        )

        val ACCENT_OPTIONS = listOf(
            0xFF3A414FL, // Obsidian Slate
            0xFF5A6373L, // Graphite
            0xFF7B8596L, // Cool Silver
            0xFF282D36L, // Deep Charcoal
            0xFF6B6E78L, // Pewter
            0xFF4A5362L, // Iron Gray
            0xFF8C96A6L, // Steel Mist
        )
    }
}
