package com.nubiatube.app

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.nubiatube.app.data.LocalStore
import com.nubiatube.app.data.YouTubeApi

class NubiaTubeApp : Application() {
    lateinit var api: YouTubeApi
        private set
    lateinit var store: LocalStore
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        val savedLang = getSharedPreferences("nubiatube_prefs", MODE_PRIVATE).getString("app_lang", "") ?: ""
        if (savedLang.isNotBlank()) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(savedLang))
        }
        api = YouTubeApi(this, cacheDir)
        store = LocalStore(this)
    }

    companion object {
        lateinit var instance: NubiaTubeApp
            private set
    }
}
