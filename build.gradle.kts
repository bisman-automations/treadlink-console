plugins {
    id("com.android.application") version "9.5.3" apply false
    // Android Gradle plugin 9 compiles Kotlin itself. Declaring the Kotlin
    // plugin here (not applied) only picks the Kotlin version it uses.
    id("org.jetbrains.kotlin.android") version "2.4.21" apply false
}
