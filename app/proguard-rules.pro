# Aroa ProGuard / R8 Rules

# 1. Privacy Protection: Strip debug/verbose log output in release builds
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
}

# 2. SQLCipher & SQLite Native Database Security
-keep class net.sqlcipher.** { *; }
-dontwarn net.sqlcipher.**
-keep class net.zetetic.** { *; }
-dontwarn net.zetetic.**
-keep class androidx.sqlite.** { *; }
-dontwarn androidx.sqlite.**

# 3. Room Database & Generated Impl
-keep class androidx.room.** { *; }
-dontwarn androidx.room.**
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase {
    public abstract <methods>;
}

# 4. Koin 4.0 Multiplatform Dependency Injection
-keep class org.koin.** { *; }
-dontwarn org.koin.**
-keep class * extends org.koin.core.module.Module { *; }
-keepclassmembers class org.koin.** { *; }

# 5. AndroidX Lifecycle ViewModels (Preserve constructors for Koin reflection)
-keep class * extends androidx.lifecycle.ViewModel { *; }
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}

# 6. Aroa Domain, Entities, and UseCases
-keep class com.aroa.app.data.local.db.entity.** { *; }
-keep class com.aroa.app.data.local.db.dao.** { *; }
-keep class com.aroa.app.data.local.db.encryption.** { *; }
-keep class com.aroa.app.domain.model.** { *; }
-keep class com.aroa.app.domain.usecase.** { *; }
-keepclassmembers class com.aroa.app.domain.usecase.** {
    <init>(...);
}

# 7. Jetpack Compose
-keepclassmembers class * {
    @androidx.compose.runtime.Composable *;
}
