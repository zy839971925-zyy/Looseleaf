# Looseleaf - MIT Licensed
# Optimized ProGuard rules for minimal APK size

# Compose
-keepclassmembers,allowobfuscation,allowshrinking class * implements androidx.compose.runtime.Recomposer {
    public <init>();
}

# Coroutines
-keepattributes Signature, *Annotation*, EnclosingMethod
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# Retrofit / OkHttp / Gson
-keepattributes Signature, Annotation, EnclosingMethod
-keep class com.looseleaf.data.model.ai.** { *; }
-keep class com.looseleaf.data.model.import.** { *; }
-dontwarn okhttp3.**
-dontwarn retrofit2.**
-keep class retrofit2.** { *; }
-keepattributes Signature
-keep class com.google.gson.examples.android.model.** { *; }

# PDFBox
-keep class org.apache.pdfbox.pdmodel.** { *; }
-keep class org.apache.pdfbox.text.** { *; }
-dontwarn org.apache.pdfbox.**
-dontwarn org.apache.fontbox.**

# Apache POI
-keep class org.apache.poi.** { *; }
-dontwarn org.apache.poi.**
-keep class org.openxmlformats.schemas.** { *; }
-dontwarn org.openxmlformats.schemas.**
-keep class org.apache.xmlbeans.** { *; }
-dontwarn org.apache.xmlbeans.**
-keep class org.apache.ooxml.support.** { *; }
-dontwarn org.apache.ooxml.support.**
# Saxon/XQuery (optional apache POI transitive deps)
-dontwarn net.sf.saxon.**
-dontwarn org.xml.sax.**
# OSGi (optional transitive dep)
-dontwarn org.osgi.framework.**
# Apache POI transitive: fontbox uses java.awt (desktop-only)
-dontwarn org.apache.fontbox.**
# Apache POI transitive: graphbuilder uses java.awt (desktop-only)
-dontwarn org.graphbuilder.**
# Apache POI transitive: log4j uses aQute.bnd / findbugs annotations (desktop-only)
-dontwarn aQute.bnd.**
-dontwarn edu.umd.cs.findbugs.**
-dontwarn org.apache.logging.log4j.util.**
# Desktop-only classes pulled in by POI transitive deps (graphbuilder/fontbox)
-dontwarn java.awt.**

# Zip4j
-keep class net.lingala.zip4j.** { *; }
-dontwarn net.lingala.zip4j.**

# Room
-keep class * extends androidx.room.RoomDatabase
-keep class * implements androidx.room.Dao
-keep,allowobfuscation,allowshrinking @interface androidx.room.*

# CommonMark
-keep class org.commonmark.** { *; }
-dontwarn org.commonmark.**

# Coil
-keep class coil2.** { *; }
-dontwarn coil2.**

# Keep entity classes for Room
-keep class com.looseleaf.data.entity.** { *; }
-keep class com.looseleaf.data.model.** { *; }

# Keep BuildConfig fields
-keep class com.looseleaf.BuildConfig { *; }

# Minify for size
-optimizations !code/simplification/arithmetic,!field/*,!class/merging/*
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}
