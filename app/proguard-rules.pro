# Recordvoice proguard rules
# Keep Room generated code and Kotlin metadata for reflection-based libs.
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep class com.recordvoice.app.data.local.** { *; }
-keepclassmembers class kotlin.Metadata { public <methods>; }
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# LAME calls native methods by their JNI names.
-keep class net.qiujuer.lame.Lame { *; }
