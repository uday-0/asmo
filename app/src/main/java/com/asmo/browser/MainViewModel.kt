package com.asmo.browser

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.asmo.browser.engine.BrowserController
import com.asmo.browser.updater.AppUpdater

class MainViewModel(application: Application) : AndroidViewModel(application) {
    val browserController = BrowserController()
    val appUpdater = AppUpdater(
        context = application,
        scope = viewModelScope,
    )

    init {
        appUpdater.checkOnLaunch()
    }

    override fun onCleared() {
        browserController.destroy()
        super.onCleared()
    }
}
