# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.

# Preserve readable crash stack traces in release builds
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve Firestore reflection annotations and DTO classes/fields
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class com.example.data.remote.**Dto { *; }
-keepclassmembers class com.example.data.remote.**Dto {
    public <init>(...);
    <fields>;
}

# Preserve Room generated database implementation constructors
-keep class * extends androidx.room.RoomDatabase {
    public <init>();
}

# Keep Glance AppWidget ActionCallback zero-argument constructors
-keep class * implements androidx.glance.appwidget.action.ActionCallback { public <init>(); }
