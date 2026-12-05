# libVLC calls back into these classes from native code.
-keep class org.videolan.libvlc.** { *; }
# yt-dlp wrapper maps JSON with Jackson by reflection.
-keep class com.yausername.** { *; }
-keep class com.fasterxml.jackson.** { *; }
-dontwarn com.fasterxml.jackson.**
# yt-dlp setup unzips its Python with Commons Compress, which looks classes up by reflection.
-keep class org.apache.commons.compress.** { *; }
-dontwarn org.apache.commons.compress.**
# Vosk talks to its native library through JNA, which needs these by name.
-keep class com.sun.jna.** { *; }
-keep class org.vosk.** { *; }
-dontwarn java.awt.**
