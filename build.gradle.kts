// Archivo de configuración a nivel de proyecto
plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.0.21" apply false
    // Plugin de Google Services (lee app/google-services.json de Firebase)
    id("com.google.gms.google-services") version "4.6.0" apply false
}
