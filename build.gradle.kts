// Plugins del proyecto; el módulo app aplica los que usa.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.compose.screenshot) apply false
    alias(libs.plugins.google.services) apply false
}
