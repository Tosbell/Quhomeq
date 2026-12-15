# QuHome Production R8 / ProGuard Configuration

# Preserve line numbers for Play Console crash deobfuscation while hiding local file paths
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve manifest-declared entry points and system services
-keep class com.example.MainActivity { *; }
-keep class com.example.InCallActivity { *; }
-keep class com.example.system.QuietInCallService { *; }
-keep class com.example.system.QuietLockAccessibilityService { *; }
-keep class com.example.system.QuietNotificationListenerService { *; }

# Keep Room database, generated implementation, DAOs, and entity classes
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.example.data.local.** { *; }

# Keep ViewModel constructors invoked via ViewModelProvider reflection
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(android.app.Application);
}
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    public <init>();
}

# Strip verbose/debug/info logs from release builds (keep Log.w/Log.e for diagnostics)
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
