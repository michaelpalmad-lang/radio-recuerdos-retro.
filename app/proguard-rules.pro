# Reglas de R8 para la versión de Google Play.

# Puente entre la pantalla (WebView) y Android: sus métodos se llaman por nombre
# desde JavaScript (window.Android.play(), etc.), así que no se pueden renombrar ni borrar.
-keepattributes JavascriptInterface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keep class cl.radiorecuerdos.retro.MainActivity$Bridge { *; }

# Servicios declarados en el manifiesto (radio y avisos push)
-keep class cl.radiorecuerdos.retro.RadioService { *; }
-keep class cl.radiorecuerdos.retro.PushService { *; }

# Mensajes de error legibles en los reportes de Play
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
