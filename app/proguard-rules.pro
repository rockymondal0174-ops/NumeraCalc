# ==============================================================================
# Numera Calc v1.0 — R8 / ProGuard Keep Rules
# ==============================================================================

# 1. Room SQLite Entities, DAOs, and Database implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-dontwarn androidx.room.paging.**

# 2. Preferences DataStore & Protobuf wire classes
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# 3. Preserve Math AST, ExactValue, and Engine Enum/Sealed hierarchies
#    (protects enum valueOf() lookups in DataStore & AST serialization)
-keep enum com.numera.calc.model.** { *; }
-keep enum com.numera.calc.engine.** { *; }
-keep class com.numera.calc.ast.** { *; }
-keep class com.numera.calc.engine.ExactValue { *; }
-keep class com.numera.calc.engine.ExactValue$* { *; }
-keep class com.numera.calc.engine.CatalogEntry { *; }
-keep class com.numera.calc.engine.ScientificConstant { *; }
-keep class com.numera.calc.engine.UnitConversion { *; }

# 4. Kotlin Coroutines & Reflection Metadata safety
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keep class kotlin.Metadata { *; }
-dontwarn kotlinx.coroutines.**

# 5. Strip verbose debug logging in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
