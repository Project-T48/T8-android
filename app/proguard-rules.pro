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
# Gson lit et écrit ces classes par réflexion, sous le nom de leurs champs : les préférences
# conservées sur l'appareil (fonctionUserPreferences), le flux temps réel et les appels HTTP de T7.
# R8 renommerait les champs, donc les clés JSON : les données déjà écrites deviendraient illisibles
# et le serveur ne comprendrait plus les modèles envoyés.
# ---------------------------------------------------------------------------------------------

# Gson et TypeToken (Gson comme Guava) lisent les types génériques dans la signature
-keepattributes Signature, InnerClasses, EnclosingMethod, *Annotation*

# modèles et énumérations de T8 conservés ou transportés en JSON
-keep class com.project_t48.t8.model.** { *; }
-keep class com.project_t48.t8.enumClass.** { *; }

# modèles et énumérations de T6, partagés avec le serveur
-keep class com.projectt48.T6.** { *; }

# les sous-classes anonymes de TypeToken portent leur type en signature : elles ne doivent ni
# disparaître ni être renommées
-keep class com.google.common.reflect.TypeToken { *; }
-keep class * extends com.google.common.reflect.TypeToken

# Gson retrouve les constantes d'une énumération par son nom
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
