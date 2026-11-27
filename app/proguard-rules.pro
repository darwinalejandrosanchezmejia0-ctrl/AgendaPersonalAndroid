-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
-keepclassmembers class kotlinx.serialization.json.** { *; }
-keepclassmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.agendapersonal.app.data.model.** { *; }
-keep class com.agendapersonal.app.ai.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
