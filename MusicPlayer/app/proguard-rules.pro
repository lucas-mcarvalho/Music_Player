# youtubedl-android: usa reflexão/Jackson internamente
-keep class com.yausername.** { *; }
-keep class org.apache.commons.compress.archivers.zip.** { *; }
-dontwarn com.fasterxml.jackson.**
-dontwarn org.apache.commons.**

# O Android cria o provedor pelo nome declarado no manifesto.
-keep class com.musicplayer.app.updates.UpdateProvider { public <init>(); }
-keep class com.musicplayer.app.updates.UpdateModel { public <init>(...); }
