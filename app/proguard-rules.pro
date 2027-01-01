
# Android 13+ only (RuntimeShader). Keep it out of line so R8 never inlines RuntimeShader
# references or casts into code that runs on Android 7-12 (1.3.1 Huawei NoClassDefFoundError).
-keep,allowobfuscation class com.neondialer.app.ui.main.Api33 { *; }
-keep,allowobfuscation class com.neondialer.app.ui.incall.GlassRefractApi33 { *; }
-keep,allowobfuscation class com.neondialer.app.ui.incall.GlassRefractApi33$* { *; }
