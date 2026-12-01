-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

-keep class com.devil.livetogather.** { *; }
-keep public class * extends android.app.Activity
-keep public class * extends android.app.Application
-keep public class * extends android.app.Service
-keep public class * extends android.content.BroadcastReceiver
-keep public class * extends android.content.ContentProvider

# Kotlin & Serialization safety
-keep class kotlin.Metadata { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Firestore models
-keepclassmembers class * {
    @com.google.firebase.firestore.** *;
}
-keep class com.google.firebase.** { *; }

# Agora native JNI
-keep class io.agora.** { *; }
-dontwarn io.agora.**

# Google Play Billing & Facebook Login
-keep class com.android.billingclient.** { *; }
-keep class com.facebook.** { *; }

# CameraX
-keep class androidx.camera.** { *; }

-dontwarn com.google.devtools.build.android.desugar.runtime.ThrowableExtension
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-dontwarn javax.annotation.**
