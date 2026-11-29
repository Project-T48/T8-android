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
# the points of the map travel in an intent as JSON (Gson)
-keep class com.project_t48.t8.map.MapPoint { *; }
# files kept on the device as JSON (Gson) outside the model package: the move left to finish, the offline
# queue, the Alerts section and the instances visited (T8 beta55..60)
-keep class com.project_t48.t8.identity.PendingMove { *; }
-keep class com.project_t48.t8.identity.KnownInstance { *; }
# the stored forms of T7 (HiF T8-VERS-T7.md, phase 2): Gson reads and writes them by their field names
-keep class com.projectt48.T7.internal.chat.LimboFile { *; }
-keep class com.projectt48.T7.internal.herald.HeraldFile { *; }
-keep class com.projectt48.T7.internal.herald.HeraldEntry { *; }

# modèles et énumérations de T6, partagés avec le serveur
-keep class com.projectt48.T6.** { *; }

# modèles chiffrés de globalEncrypt-core : modelUnify 3.2.0 vérifie que le type annoncé par l'enveloppe
# est exactement la classe demandée, un nom obfusqué serait refusé
-keep class com.projectt48.globalEncryptCore.model.** { *; }

# les sous-classes anonymes de TypeToken portent leur type en signature : elles ne doivent ni
# disparaître ni être renommées
-keep class com.google.common.reflect.TypeToken { *; }
-keep class * extends com.google.common.reflect.TypeToken

# Gson retrouve les constantes d'une énumération par son nom
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# ---------------------------------------------------------------------------------------------
# Classes absentes d'Android que les bibliothèques maison ne touchent que sur des chemins que T8
# n'emprunte pas. R8 échoue sur toute référence manquante, même jamais exécutée.
#  - commons-compress : zstd, brotli et xz sont des compresseurs facultatifs ; T7 chiffre sans
#    compression (setCompress(false)), seuls gzip et deflate du JDK servent.
#  - snakeyaml : java.beans n'est lu que pour peupler des JavaBeans ; modelUnify ne charge que des
#    documents en Map / List.
#  - javax.xml.stream : modelUnify teste en StAX qu'un texte commençant par « < » est du XML.
#    ATTENTION : Android n'a pas StAX. Ce -dontwarn ne fait que taire le build ; un message dont
#    le texte commence par « < » reste à traiter côté modelUnify (voir EncryptionClasspathTest).
# ---------------------------------------------------------------------------------------------
-dontwarn com.github.luben.zstd.**
-dontwarn org.brotli.dec.**
-dontwarn org.tukaani.xz.**
-dontwarn java.beans.**
-dontwarn javax.xml.stream.**
