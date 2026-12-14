package com.asmo.browser.engine

import android.content.Context
import com.asmo.browser.config.AppConfig
import com.asmo.browser.config.PureJson
import java.io.File
import java.util.UUID

data class SavedTabRecord(
    val id: String,
    val url: String,
    val title: String,
    val isHomeScreen: Boolean,
    val isDesktopMode: Boolean,
    val pageScalePercent: Int,
)

data class RestoredSessionSnapshot(
    val activeProfileId: String,
    val profileTabs: Map<String, List<SavedTabRecord>>,
    val activeNormalTabIds: Map<String, String>,
)

object SessionJsonCodec {
    fun serializeWorkspace(state: BrowserWorkspaceState): String {
        val profilesObj = linkedMapOf<String, Any?>()
        state.profileTabs.forEach { (profileId, tabs) ->
            val arr = tabs.mapNotNull { tab ->
                if (tab.isPrivate) {
                    null
                } else {
                    linkedMapOf<String, Any?>(
                        "id" to tab.id,
                        "url" to if (tab.isHomeScreen) "" else tab.url,
                        "title" to if (tab.isHomeScreen) "Home" else tab.title,
                        "isHomeScreen" to tab.isHomeScreen,
                        "isDesktopMode" to tab.isDesktopMode,
                        "pageScalePercent" to tab.pageScalePercent,
                    )
                }
            }
            profilesObj[profileId] = arr
        }

        val activeIdsObj = linkedMapOf<String, Any?>()
        state.activeNormalTabIds.forEach { (profileId, tabId) ->
            activeIdsObj[profileId] = tabId
        }

        val root = linkedMapOf<String, Any?>(
            "activeProfileId" to state.activeProfileId,
            "profileTabs" to profilesObj,
            "activeNormalTabIds" to activeIdsObj,
        )
        return PureJson.encode(root)
    }

    fun deserialize(
        rawJson: String?,
        validProfileIds: Set<String>,
    ): RestoredSessionSnapshot? {
        if (rawJson.isNullOrBlank()) return null
        return runCatching {
            val root = PureJson.parse(rawJson) as? Map<*, *> ?: return null
            val savedActiveProfile = (root["activeProfileId"] as? String)
                .orEmpty()
                .ifBlank { BrowserProfile.DEFAULT_PROFILE_ID }
            val resolvedActiveProfile = if (savedActiveProfile in validProfileIds) {
                savedActiveProfile
            } else {
                validProfileIds.firstOrNull() ?: BrowserProfile.DEFAULT_PROFILE_ID
            }

            val tabsMap = linkedMapOf<String, List<SavedTabRecord>>()
            val profilesObj = root["profileTabs"] as? Map<*, *>
            profilesObj?.forEach { (rawProfileId, rawList) ->
                val profileId = rawProfileId as? String ?: return@forEach
                if (profileId !in validProfileIds) return@forEach
                val arr = rawList as? List<*> ?: return@forEach
                val tabs = buildList {
                    for (rawItem in arr) {
                        val obj = rawItem as? Map<*, *> ?: continue
                        val id = (obj["id"] as? String).orEmpty().ifBlank { UUID.randomUUID().toString() }
                        val rawUrl = (obj["url"] as? String).orEmpty().trim()
                        val isHomeFlag = (obj["isHomeScreen"] as? Boolean) ?: rawUrl.isEmpty()
                        val isHome = isHomeFlag || rawUrl.isEmpty()
                        val title = if (isHome) {
                            "Home"
                        } else {
                            (obj["title"] as? String).orEmpty().ifBlank { UrlResolver.extractDisplayDomain(rawUrl) }
                        }
                        val isDesktop = (obj["isDesktopMode"] as? Boolean) ?: false
                        val scale = AppConfig.clampPageScalePercent(
                            (obj["pageScalePercent"] as? Number)?.toInt() ?: AppConfig.DEFAULT_PAGE_SCALE_PERCENT,
                        )
                        add(
                            SavedTabRecord(
                                id = id,
                                url = if (isHome) "" else rawUrl,
                                title = title,
                                isHomeScreen = isHome,
                                isDesktopMode = isDesktop,
                                pageScalePercent = scale,
                            ),
                        )
                    }
                }
                if (tabs.isNotEmpty()) {
                    tabsMap[profileId] = tabs
                }
            }

            val activeIdsMap = linkedMapOf<String, String>()
            val activeIdsObj = root["activeNormalTabIds"] as? Map<*, *>
            activeIdsObj?.forEach { (rawProfileId, rawTabId) ->
                val profileId = rawProfileId as? String ?: return@forEach
                val tabsForProfile = tabsMap[profileId].orEmpty()
                if (tabsForProfile.isEmpty()) return@forEach
                val activeId = rawTabId as? String ?: ""
                val resolved = if (tabsForProfile.any { it.id == activeId }) {
                    activeId
                } else {
                    tabsForProfile.first().id
                }
                activeIdsMap[profileId] = resolved
            }

            RestoredSessionSnapshot(
                activeProfileId = resolvedActiveProfile,
                profileTabs = tabsMap,
                activeNormalTabIds = activeIdsMap,
            )
        }.getOrNull()
    }
}

class SessionStore(context: Context) {
    private val sessionFile = File(context.applicationContext.filesDir, FILE_NAME)

    fun loadSession(validProfileIds: Set<String>): RestoredSessionSnapshot? {
        val raw = runCatching {
            if (sessionFile.exists() && sessionFile.isFile) sessionFile.readText() else null
        }.getOrNull()
        return SessionJsonCodec.deserialize(raw, validProfileIds)
    }

    fun saveWorkspace(state: BrowserWorkspaceState) {
        val encoded = SessionJsonCodec.serializeWorkspace(state)
        runCatching {
            sessionFile.writeText(encoded)
        }
    }

    private companion object {
        const val FILE_NAME = "session_tabs.json"
    }
}
