# Keep Firestore & Firebase model classes intact under R8 Full Mode
-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*
-keep @androidx.annotation.Keep class * { *; }
-keep class com.example.model.** { *; }

# Keep Google Sign-In / Credential Manager & Firebase Auth reflection hooks
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keep class androidx.credentials.** { *; }
-keep class com.google.firebase.firestore.** { *; }
-keep class com.google.firebase.auth.** { *; }

# Keep Kotlin reflection metadata used by DataStore & Firestore
-keep class kotlin.Metadata { *; }
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
