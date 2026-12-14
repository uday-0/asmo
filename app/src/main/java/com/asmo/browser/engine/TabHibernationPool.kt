package com.asmo.browser.engine

object TabHibernationPool {
    fun effectiveMaxWarmViews(
        policy: TabHibernationPolicy,
        batterySaverMode: Boolean,
    ): Int {
        if (batterySaverMode) return 1
        return policy.maxWarmViews.coerceAtLeast(1)
    }

    fun selectTabsToHibernate(
        mruOrder: List<String>,
        warmTabIds: Set<String>,
        activeTabId: String?,
        protectedTabIds: Set<String> = emptySet(),
        maxWarmViews: Int,
    ): List<String> {
        if (warmTabIds.isEmpty()) return emptyList()
        val limit = maxWarmViews.coerceAtLeast(1)
        val keepSet = linkedSetOf<String>()

        if (activeTabId != null && activeTabId in warmTabIds) {
            keepSet += activeTabId
        }
        protectedTabIds.forEach { protectedId ->
            if (protectedId in warmTabIds) {
                keepSet += protectedId
            }
        }
        for (id in mruOrder) {
            if (keepSet.size >= limit) break
            if (id in warmTabIds) {
                keepSet += id
            }
        }

        return warmTabIds.filter { it !in keepSet }
    }
}
