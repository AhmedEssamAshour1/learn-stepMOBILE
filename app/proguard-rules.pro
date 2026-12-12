# Keep default Android ProGuard rules
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# Google LiteRT-LM JNI and Kotlin API classes
-keep class com.google.ai.edge.litertlm.** { *; }
-dontwarn com.google.ai.edge.litertlm.**

# Kotlin Serialization & Data Models
-keepattributes RuntimeVisibleAnnotations, AnnotationDefault
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.example.model.**$$serializer { *; }
-keepclassmembers class com.example.model.** {
    *** Companion;
}
-keep class com.example.model.** { *; }
-keep class com.example.ai.** { *; }
-keep class com.example.data.local.** { *; }

# Jetpack Glance AppWidget & WorkManager workers
-keep class com.example.widget.** { *; }
-keep class com.example.service.** { *; }
-keep public class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# OkHttp optional platform classes
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
