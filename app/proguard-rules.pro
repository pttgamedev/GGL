-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}

# App domain, local Room models/DAOs, and Play configuration
-keep class com.ggl.girlguylove.domain.** { *; }
-keep class com.ggl.girlguylove.data.local.** { *; }
-keep class com.ggl.girlguylove.config.** { *; }

# Google Play Games Services v2 & Billing
-keep class com.google.android.gms.games.** { *; }
-keep class com.android.billingclient.** { *; }
-dontwarn com.google.android.gms.**
