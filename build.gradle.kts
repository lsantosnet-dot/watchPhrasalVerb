buildscript {
    dependencies {
        // O AGP 9 traz o Kotlin embutido; esta linha fixa a versão usada.
        classpath(libs.kotlin.gradle)
    }
}
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
}
