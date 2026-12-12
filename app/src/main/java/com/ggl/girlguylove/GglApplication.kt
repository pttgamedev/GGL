package com.ggl.girlguylove

import android.app.Application
import android.content.Context
import com.ggl.girlguylove.audio.GglSoundManager
import com.ggl.girlguylove.config.LocaleHelper
import com.ggl.girlguylove.data.local.GglDatabase
import com.ggl.girlguylove.data.local.PreferencesRepository
import com.ggl.girlguylove.location.LocationHelper
import com.ggl.girlguylove.play.PlayBillingManager
import com.ggl.girlguylove.play.PlayGamesManager
import org.maplibre.android.MapLibre

class GglApplication : Application() {
    lateinit var database: GglDatabase
        private set
    lateinit var preferencesRepository: PreferencesRepository
        private set
    lateinit var playGamesManager: PlayGamesManager
        private set
    lateinit var playBillingManager: PlayBillingManager
        private set
    lateinit var locationHelper: LocationHelper
        private set
    lateinit var soundManager: GglSoundManager
        private set

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LocaleHelper.wrapContext(base))
    }

    override fun onCreate() {
        super.onCreate()
        MapLibre.getInstance(this)
        database = GglDatabase.getInstance(this)
        preferencesRepository = PreferencesRepository(this)
        playGamesManager = PlayGamesManager(this, preferencesRepository)
        playGamesManager.initializeIfConfigured()
        playBillingManager = PlayBillingManager(this)
        playBillingManager.startConnection()
        locationHelper = LocationHelper(this)
        soundManager = GglSoundManager(this)
    }

    override fun onTerminate() {
        soundManager.release()
        playBillingManager.endConnection()
        super.onTerminate()
    }
}
