package com.evolve.app

import android.app.Application
import android.os.Build.VERSION.SDK_INT
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import com.evolve.app.data.AppContainer
import com.evolve.app.notifications.EvolveNotifications
import com.evolve.app.push.PushSetup

/** Configura Coil para los GIFs, los canales de notificación, FCM y el contenedor. */
class EvolveApplication : Application(), ImageLoaderFactory {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        com.evolve.app.ui.Strings.init(this)
        com.evolve.app.data.ExerciseNames.init(this)
        container = AppContainer(this)
        EvolveNotifications.createChannels(this)
        PushSetup.start(this)
        container.settings.reminder.value.let {
            container.reminders.migrateFromAlarms(it.enabled, it.hour, it.minute)
        }
    }

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .components {
                if (SDK_INT >= 28) add(ImageDecoderDecoder.Factory()) else add(GifDecoder.Factory())
            }
            .build()
}
