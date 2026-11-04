# Aroa ProGuard / R8 Rules

# 1. Privacy Protection: Strip debug/verbose log output in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
}

# 2. Comprehensive Aroa Application Invariant
# Prevent R8 from stripping, obfuscating, or renaming any Aroa class, interface, method, or constructor.
-keep class com.aroa.** { *; }
-keepclassmembers class com.aroa.** { *; }
-dontwarn com.aroa.**

# 3. Preserve Enums
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    **[] $VALUES;
}

# 4. SQLCipher & SQLite Native Database Security
-keep class net.sqlcipher.** { *; }
-dontwarn net.sqlcipher.**
-keep class net.zetetic.** { *; }
-dontwarn net.zetetic.**
-keep class androidx.sqlite.** { *; }
-dontwarn androidx.sqlite.**

# 5. Room Database & Generated Impl
-keep class androidx.room.** { *; }
-dontwarn androidx.room.**
-keep class * extends androidx.room.RoomDatabase {
    <init>();
    public abstract <methods>;
}
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class * extends androidx.room.EntityDeletionOrUpdateAdapter { *; }
-keep class * extends androidx.room.EntityInsertionAdapter { *; }
-keep class * extends androidx.room.SharedSQLiteStatement { *; }

# 6. Koin 4.0 Multiplatform Dependency Injection
-keep class org.koin.** { *; }
-dontwarn org.koin.**
-keep class * extends org.koin.core.module.Module { *; }
-keepclassmembers class org.koin.** { *; }

# 7. AndroidX Lifecycle ViewModels
-keep class * extends androidx.lifecycle.ViewModel { *; }
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}

# 8. Jetpack Compose
-keepclassmembers class * {
    @androidx.compose.runtime.Composable *;
}

# 9. Biometrics & Security
-keep class androidx.biometric.** { *; }
-dontwarn androidx.biometric.**

# 10. DataStore Preferences
-keep class androidx.datastore.** { *; }
-dontwarn androidx.datastore.**
