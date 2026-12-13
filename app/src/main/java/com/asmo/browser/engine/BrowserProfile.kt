package com.asmo.browser.engine

enum class ProfileIconKey(
    val wireKey: String,
    val label: String,
) {
    CIRCLE("circle", "Circle"),
    RING("ring", "Ring"),
    DIAMOND("diamond", "Diamond"),
    SQUARE("square", "Square"),
    TRIANGLE("triangle", "Triangle"),
    HEXAGON("hexagon", "Hexagon"),
    CROSS("cross", "Cross"),
    ORBIT("orbit", "Orbit"),
    ;

    companion object {
        fun fromWireKey(key: String?): ProfileIconKey {
            val normalized = key?.trim()?.lowercase()
            return entries.firstOrNull { it.wireKey == normalized }
                ?: when (normalized) {
                    "person" -> CIRCLE
                    "briefcase" -> SQUARE
                    "phone" -> DIAMOND
                    "building" -> HEXAGON
                    "rocket" -> TRIANGLE
                    "star" -> ORBIT
                    "book" -> RING
                    "code" -> CROSS
                    else -> CIRCLE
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
            iconKey = ProfileIconKey.CIRCLE,
            accentTint = 0xFF2563EBL,
            isDefault = true,
        )

        val ACCENT_OPTIONS = listOf(
            0xFF2563EBL, // Blue
            0xFF635BFFL, // Indigo
            0xFF10B981L, // Emerald
            0xFFF59E0BL, // Amber
            0xFFEC4899L, // Rose
            0xFF8B5CF6L, // Violet
            0xFF06B6D4L, // Cyan
        )
    }
}
