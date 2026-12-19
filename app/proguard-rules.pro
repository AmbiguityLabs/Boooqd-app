# Project-specific ProGuard / R8 rules for boooqd (OpenShelf)

# Preserve clean, readable stack traces for release diagnostics
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile

# Keep Rust JNI native bridges and callback signatures intact
-keep class com.example.engine.rust.NativeRustPdfBridge { *; }
-keep interface com.example.engine.rust.RustProgressCallback { *; }
-keep class com.example.openshelf.core.BoooqdNativeCore { *; }
-keep class com.example.openshelf.core.PdfProbeReport { *; }

# Keep Application, Activities, ViewModels, and WorkManager Worker entry points
-keep class com.example.BoooqdApplication { *; }
-keep class com.example.MainActivity { *; }
-keep class com.example.PdfShareChooserActivity { *; }
-keep class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}
-keep class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(android.app.Application);
    public <init>(android.app.Application, ...);
}
# AndroidViewModel/ViewModel constructors above cover instantiation safely without pinning every coroutine lambda.
-keep class com.example.openshelf.data.BookUploadWorker { *; }
-keep class com.example.openshelf.data.CatalogBackgroundSyncWorker { *; }
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.room.RoomDatabase {
    public <init>();
    <init>(...);
    *;
}
-keep class androidx.work.impl.WorkDatabase { *; }
-keep class androidx.work.impl.WorkDatabase_Impl { *; }
-keep class * extends androidx.work.InputMerger {
    public <init>();
}
-keep class * extends androidx.work.WorkerFactory {
    public <init>(...);
}
-keep class * extends androidx.startup.Initializer {
    public <init>();
}
-keep class androidx.work.impl.background.systemjob.SystemJobService { *; }
-keep class androidx.work.impl.background.systemalarm.SystemAlarmService { *; }
-keep class androidx.work.impl.foreground.SystemForegroundService { *; }
-keep class androidx.datastore.** { *; }

# Keep Credential Manager & Google Identity Services reflective classes
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-dontwarn androidx.credentials.**
-dontwarn com.google.android.libraries.identity.googleid.**

# OkHttp / Okio optional platform warnings
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Coil reflection-safe decoders & ImageLoaderFactory
-keep class coil.ImageLoaderFactory { *; }
-keep class * implements coil.ImageLoaderFactory { *; }

# Keep Kotlin Metadata & Coroutines internals safe under R8 full mode
-keepclassmembers class kotlin.Metadata {
    public <methods>;
}
-dontwarn kotlin.reflect.**

# Keep API 35 PdfRenderer.Page.searchText reflection call safe under R8
-keepclassmembers class android.graphics.pdf.PdfRenderer$Page {
    public java.util.List searchText(java.lang.String);
}
