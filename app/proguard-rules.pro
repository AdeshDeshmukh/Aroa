# Aroa ProGuard / R8 Rules

# 1. Privacy Protection: Strip all debug/verbose/info log output in release builds
# Zero sensitive logs leak to system Logcat
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# 2. SQLCipher Database Security
-keep class net.sqlcipher.** { *; }
-dontwarn net.sqlcipher.**
-keep class net.zetetic.** { *; }
-dontwarn net.zetetic.**

# 3. Room Database
-keep class androidx.room.** { *; }
-dontwarn androidx.room.**

# 4. Hilt Dependency Injection
-keep class com.google.dagger.** { *; }
-keep class dagger.hilt.** { *; }

# 5. Jetpack Compose
-keepclassmembers class * {
    @androidx.compose.runtime.Composable *;
}
