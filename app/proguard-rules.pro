# Preserve source line numbers for readable release crash stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Kotlin reflection metadata (used by Moshi KotlinJsonAdapterFactory & enum lookups)
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keep class kotlin.Metadata { *; }

# Moshi @JsonClass models and generated adapters (BackupManager & OnlineIconPackManager)
-keep @com.squareup.moshi.JsonClass class * { *; }
-keep class com.example.backup.*JsonAdapter { *; }
-keep class com.example.systemintegration.*JsonAdapter { *; }
-keepclassmembers class com.example.backup.** {
    <fields>;
    <init>(...);
}
-keepclassmembers class com.example.systemintegration.RemoteIconManifest {
    <fields>;
    <init>(...);
}
-keepclassmembers class com.example.systemintegration.StoredIconPackIndex {
    <fields>;
    <init>(...);
}
-keepclassmembers class com.example.systemintegration.StoredIconPackRecord {
    <fields>;
    <init>(...);
}

# Keep enum values() and valueOf(String) for DataStore/Backup serialization
-keepclassmembers enum com.example.core.* {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Room database implementations
-keep class * extends androidx.room.RoomDatabase {
    public <init>();
}
-keep class com.example.data.local.**_Impl { *; }

# Keep AndroidX Biometric / DataStore safe under R8 full mode
-dontwarn androidx.biometric.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
