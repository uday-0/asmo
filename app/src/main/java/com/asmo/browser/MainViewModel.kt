package com.asmo.browser

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.asmo.browser.engine.BrowserTabManager
import com.asmo.browser.updater.AppUpdater

class MainViewModel(application: Application) : AndroidViewModel(application) {
    val tabManager = BrowserTabManager(
        context = application,
        scope = viewModelScope,
    )
    val appUpdater = AppUpdater(
        context = application,
        scope = viewModelScope,
    )

    init {
        appUpdater.checkOnLaunch()
    }

    override fun onCleared() {
        tabManager.destroyAll()
        super.onCleared()
    }
}
