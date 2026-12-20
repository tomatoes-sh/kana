-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keep @kotlinx.serialization.Serializable class app.kana.learn.** { *; }
-keepclassmembers class app.kana.learn.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclasseswithmembers class app.kana.learn.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class kotlinx.serialization.** { *; }
-keep class app.kana.learn.model.** { *; }
-keep class app.kana.learn.data.** { *; }
-keep class app.kana.learn.audio.** { *; }
-keep class app.kana.learn.sync.** { *; }
-keep class com.airbnb.lottie.** { *; }
-dontwarn com.airbnb.lottie.**
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.android.gms.**
-keep class androidx.credentials.** { *; }
-dontwarn androidx.credentials.**
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn com.google.android.libraries.identity.googleid.**
-keep class com.github.luben.zstd.** { *; }
-dontwarn com.github.luben.zstd.**
-dontwarn org.apache.commons.compress.**
-dontwarn androidx.media3.**
