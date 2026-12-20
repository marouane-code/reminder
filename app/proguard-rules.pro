# ProGuard / R8 rules for EyeCare
-keepattributes *Annotation*
-keepclassmembers class * extends androidx.room.RoomDatabase {
    void <init>();
}
