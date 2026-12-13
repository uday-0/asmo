package com.asmo.browser.engine

enum class ProfileIconKey(
    val wireKey: String,
    val label: String,
) {
    PERSON("person", "Person"),
    BRIEFCASE("briefcase", "Work"),
    PHONE("phone", "Mobile"),
    BUILDING("building", "Office"),
    ROCKET("rocket", "Projects"),
    STAR("star", "Favorites"),
    BOOK("book", "Reading"),
    CODE("code", "Dev"),
    ;

    companion object {
        fun fromWireKey(key: String?): ProfileIconKey {
            return entries.firstOrNull { it.wireKey.equals(key, ignoreCase = true) } ?: PERSON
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
            accentTint = 0xFF007AFFL,
            isDefault = true,
        )

        val ACCENT_OPTIONS = listOf(
            0xFF007AFFL, // iOS Blue
            0xFF5856D6L, // Indigo
            0xFF34C759L, // Green
            0xFFFF9500L, // Amber
            0xFFFF2D55L, // Pink
            0xFFAF52DEL, // Purple
            0xFF00C7BEL, // Teal
        )
    }
}
