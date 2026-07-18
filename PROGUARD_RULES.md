# Looseleaf ProGuard Rules Reference

**File**: `app/proguard-rules.pro`

ProGuard (R8) is enabled for release builds. The following rules are defined:

## Compose

```proguard
-keepclassmembers,allowobfuscation,allowshrinking class * implements androidx.compose.runtime.Recomposer {
    public <init>();
}
```

Keeps the default constructor for Compose's `Recomposer` implementation. Without this rule, R8 may shrink or obfuscate the constructor, causing `ComposeView` initialization to fail at runtime.

## Coroutines

```proguard
-keepattributes Signature, *Annotation*, EnclosingMethod
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
```

- Preserves method signatures, annotations, and enclosing method metadata required by coroutines.
- Keeps `MainDispatcherFactory` and `CoroutineExceptionHandler` class names intact so the coroutine dispatcher can locate them via ServiceLoader.

## Retrofit / OkHttp / Gson

```proguard
-keepattributes Signature, Annotation, EnclosingMethod
-keep class com.looseleaf.data.model.ai.** { *; }
-keep class com.looseleaf.data.model.import.** { *; }
-dontwarn okhttp3.**
-dontwarn retrofit2.**
-keep class retrofit2.** { *; }
-keepattributes Signature
-keep class com.google.gson.examples.android.model.** { *; }
```

- Keeps all Retrofit adapter classes and the app's API model classes (`data.model.ai.*`, `data.model.import.*`).
- Suppresses warnings for OkHttp and Retrofit internal classes.
- Ensures Retrofit-generated adapter classes are not obfuscated.

## PDFBox

```proguard
-keep class org.apache.pdfbox.pdmodel.** { *; }
-keep class org.apache.pdfbox.text.** { *; }
-dontwarn org.apache.pdfbox.**
```

Keeps PDFBox classes used for PDF content extraction during file import. Suppresses warnings for internal PDFBox dependencies.

## Apache POI

```proguard
-keep class org.apache.poi.** { *; }
-dontwarn org.apache.poi.**
```

Keeps all Apache POI classes used for Word document (.docx, .doc) extraction. Suppresses warnings for POI's optional dependencies.

## Zip4j

```proguard
-keep class net.lingala.zip4j.** { *; }
-dontwarn net.lingala.zip4j.**
```

Keeps Zip4j classes used for ZIP archive import/export. Suppresses warnings for internal Zip4j dependencies.

## CommonMark

```proguard
-keep class org.commonmark.** { *; }
-dontwarn org.commonmark.**
```

Keeps CommonMark parser classes used for Markdown import. Suppresses warnings.

## Room

```proguard
-keep class * extends androidx.room.RoomDatabase
-keep class * implements androidx.room.Dao
-keep,allowobfuscation,allowshrinking @interface androidx.room.*
```

- Keeps all `RoomDatabase` subclasses (e.g., `AppDatabase`) -- required for Room's compile-time code generation.
- Keeps all `Dao` implementations -- Room generates code that references DAO interfaces at runtime.
- Preserves Room annotation processing.

## Coil

```proguard
-keep class coil2.** { *; }
-dontwarn coil2.**
```

Keeps Coil 2.x image loading classes used for notebook cover photo async loading. Suppresses warnings for Coil's internal dependencies.

## Entity Classes

```proguard
-keep class com.looseleaf.data.entity.** { *; }
-keep class com.looseleaf.data.model.** { *; }
```

Keeps all Room entity classes and data model classes. These are referenced by generated DAO code and must not be obfuscated or shrunk.

## BuildConfig

```proguard
-keep class com.looseleaf.BuildConfig { *; }
```

Prevents R8 from removing `BuildConfig` fields that may be accessed at runtime (e.g., version name, build type).

## Serializable

```proguard
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}
```

Preserves serialization methods for classes implementing `Serializable`, used in backup/restore IPC.

## Minification

```proguard
-printmapping proguard.map
-applymapping proguard.map
```

Generates a mapping file (`proguard.map`) for stack trace deobfuscation. Applies the mapping consistently across builds.

Optimization flags:
```proguard
-optimizations !code/simplification/arithmetic,!field/*,!class/merging/*
```

Disables arithmetic simplification, field optimization, and class merging to avoid breaking reflection-based libraries (Room, Retrofit, Coil).

## Build Configuration

In `build.gradle.kts`, minification is enabled for release builds:

```kotlin
buildTypes {
    release {
        isMinifyEnabled = true
        proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        ndk {
            abiFilters += listOf("armeabi-v7a", "arm64-v8a", "x86_64")
        }
    }
}
```

ABI filters restrict the release APK to 3 architectures to reduce size.
