# Shashwat Launcher — ProGuard / R8 optimization rules
# Developed by Shashwat Mishra

# Preserve line numbers for clean crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
-dontwarn kotlinx.coroutines.debug.**
-dontwarn kotlin.coroutines.jvm.internal.**

# Kotlin metadata & annotations
-keepattributes *Annotation*,InnerClasses,Signature,EnclosingMethod

# DataStore Preferences & Protobuf runtime
-keep class androidx.datastore.** { *; }
-keepclassmembers class androidx.datastore.preferences.protobuf.** {
    <fields>;
    <methods>;
}
-dontwarn androidx.datastore.**

# Coil image loader & OkHttp / Okio optional deps
-keep class coil.** { *; }
-dontwarn coil.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn java.lang.invoke.StringConcatFactory

# Jetpack Compose & ViewModel safety
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(android.app.Application);
}
-keep @androidx.compose.runtime.Immutable class * { *; }
-keep @androidx.compose.runtime.Stable class * { *; }

# Keep custom AppWidgetHostView & data models
-keep class com.example.util.LauncherAppWidgetHostView { *; }
-keep class com.example.data.model.** { *; }

# Keep Android hidden reflection call used for swipe-down shade expansion
-dontwarn android.app.StatusBarManager
