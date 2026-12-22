# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile

# ---------------------------------------------------------------------------------------------
# Gson reads and writes these classes by reflection, under the names of their fields: the preferences
# kept on the device (fonctionUserPreferences), the real-time stream and T7's HTTP calls.
# R8 would rename the fields, hence the JSON keys: data already written would become unreadable
# and the server would no longer understand the models sent.
# ---------------------------------------------------------------------------------------------

# Gson and TypeToken (Gson's as well as Guava's) read generic types from the signature
-keepattributes Signature, InnerClasses, EnclosingMethod, *Annotation*

# T8 models and enumerations kept or carried as JSON
-keep class com.project_t48.t8.model.** { *; }
-keep class com.project_t48.t8.enumClass.** { *; }
# the points of the map travel in an intent as JSON (Gson)
-keep class com.project_t48.t8.map.MapPoint { *; }
# the stored forms of T7 (HiF T8-VERS-T7.md, phase 2): Gson reads and writes them by their field names
-keep class com.projectt48.T7.internal.chat.LimboFile { *; }
-keep class com.projectt48.T7.internal.herald.HeraldFile { *; }
-keep class com.projectt48.T7.internal.herald.HeraldEntry { *; }
# the move left to finish, the Ark and the Narthexes visited (T7 1.3.6)
-keep class com.projectt48.T7.internal.identity.ExodusFile { *; }
-keep class com.projectt48.T7.internal.identity.ArkFile { *; }
-keep class com.projectt48.T7.internal.identity.NarthexEntry { *; }

# T6 models and enumerations, shared with the server
-keep class com.projectt48.T6.** { *; }

# encrypted models of globalEncrypt-core: modelUnify 3.2.0 checks that the type announced by the envelope is exactly
# the requested class, an obfuscated name would be refused
-keep class com.projectt48.globalEncryptCore.model.** { *; }

# anonymous subclasses of TypeToken carry their type in their signature: they must neither disappear nor be renamed
-keep class com.google.common.reflect.TypeToken { *; }
-keep class * extends com.google.common.reflect.TypeToken

# Gson finds the constants of an enumeration by their name
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# ---------------------------------------------------------------------------------------------
# Classes missing from Android that the in-house libraries only touch on paths T8 never takes.
# R8 fails on any missing reference, even one that never runs.
#  - commons-compress: zstd, brotli and xz are optional compressors; T7 encrypts without
#    compression (setCompress(false)), only the JDK's gzip and deflate are used.
#  - snakeyaml: java.beans is only read to populate JavaBeans; modelUnify only loads
#    documents as Map / List.
#  - javax.xml.stream: modelUnify tests with StAX whether a text starting with « < » is XML.
#    WARNING: Android has no StAX. This -dontwarn only silences the build; a message whose
#    text starts with « < » remains to be handled in modelUnify (see EncryptionClasspathTest).
# ---------------------------------------------------------------------------------------------
-dontwarn com.github.luben.zstd.**
-dontwarn org.brotli.dec.**
-dontwarn org.tukaani.xz.**
-dontwarn java.beans.**
-dontwarn javax.xml.stream.**
