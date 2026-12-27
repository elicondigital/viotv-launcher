# Keep launcher entry points.
-keep class dev.tvhome.launcher.MainActivity { *; }
-keep class dev.tvhome.launcher.LauncherApplication { *; }

# JSON models and parsers used without reflection still need stable names for debugging,
# and Compose / Coil look up application classes at runtime.
-keep class dev.tvhome.launcher.data.** { *; }
-keep class androidx.tv.** { *; }
-keep class androidx.compose.** { *; }
-keep class coil.** { *; }
-keep class coil.compose.** { *; }

# HttpURLConnection stack; keep optional transitive networking warnings quiet.
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn kotlinx.coroutines.**

-keepattributes Signature, InnerClasses, EnclosingMethod, RuntimeVisibleAnnotations, AnnotationDefault
-keepclassmembers class * {
    @androidx.compose.runtime.Composable <methods>;
}
