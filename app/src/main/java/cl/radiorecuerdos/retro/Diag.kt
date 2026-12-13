package cl.radiorecuerdos.retro

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Registro de diagnóstico: anota qué le pasa a la radio (pausas, cortes, cierres del sistema)
 * para que un oyente pueda enviarlo por WhatsApp si la radio se queda muda.
 */
object Diag {
    private var file: File? = null
    private val fmt = SimpleDateFormat("dd/MM HH:mm:ss", Locale.US)
    @Volatile private var ready = false

    fun init(ctx: Context) {
        if (ready) return
        ready = true
        file = File(ctx.filesDir, "diagnostico.txt")
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            log("FALLO: " + android.util.Log.getStackTraceString(e).take(1500))
            prev?.uncaughtException(t, e)
        }
        log("=== app iniciada · v${BuildConfig.VERSION_NAME} · ${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE}")
        logSettings(ctx)
        logExits(ctx)
    }

    @Synchronized
    fun log(msg: String) {
        val f = file ?: return
        try {
            if (f.length() > 120_000) {
                val keep = f.readLines().takeLast(400)
                f.writeText(keep.joinToString("\n") + "\n")
            }
            f.appendText(fmt.format(Date()) + "  " + msg + "\n")
        } catch (_: Exception) {
        }
    }

    fun read(): String = try {
        file?.readLines()?.takeLast(250)?.joinToString("\n") ?: ""
    } catch (_: Exception) { "" }

    private fun logSettings(ctx: Context) {
        try {
            val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
            val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val sb = StringBuilder("ajustes: ")
            sb.append("bateria_sin_restriccion=").append(pm.isIgnoringBatteryOptimizations(ctx.packageName))
            sb.append(" ahorro_energia=").append(pm.isPowerSaveMode)
            if (Build.VERSION.SDK_INT >= 28) {
                sb.append(" segundo_plano_restringido=").append(am.isBackgroundRestricted)
                val us = ctx.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
                sb.append(" grupo_espera=").append(us.appStandbyBucket)
            }
            sb.append(" notificaciones=").append(NotificationManagerCompat.from(ctx).areNotificationsEnabled())
            log(sb.toString())
        } catch (e: Exception) {
            log("ajustes: no se pudieron leer (${e.javaClass.simpleName})")
        }
    }

    /** Por qué se cerró la app las últimas veces (Android 11 o superior). */
    private fun logExits(ctx: Context) {
        if (Build.VERSION.SDK_INT < 30) return
        try {
            val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            for (x in am.getHistoricalProcessExitReasons(ctx.packageName, 0, 5)) {
                val why = when (x.reason) {
                    ApplicationExitInfo.REASON_ANR -> "app no respondía (ANR)"
                    ApplicationExitInfo.REASON_CRASH -> "fallo de la app"
                    ApplicationExitInfo.REASON_CRASH_NATIVE -> "fallo nativo"
                    ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "sistema: uso excesivo"
                    ApplicationExitInfo.REASON_EXIT_SELF -> "se cerró sola (normal)"
                    ApplicationExitInfo.REASON_FREEZER -> "sistema: congelada"
                    ApplicationExitInfo.REASON_LOW_MEMORY -> "sistema: poca memoria"
                    ApplicationExitInfo.REASON_OTHER -> "sistema: otro"
                    ApplicationExitInfo.REASON_PERMISSION_CHANGE -> "cambio de permisos"
                    ApplicationExitInfo.REASON_SIGNALED -> "sistema: proceso terminado"
                    ApplicationExitInfo.REASON_USER_REQUESTED -> "usuario la cerró / forzó detención"
                    ApplicationExitInfo.REASON_USER_STOPPED -> "usuario la detuvo"
                    ApplicationExitInfo.REASON_DEPENDENCY_DIED -> "dependencia cerrada"
                    else -> "motivo ${x.reason}"
                }
                val imp = when (x.importance) {
                    ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND -> "en pantalla"
                    ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND_SERVICE -> "sonando (servicio activo)"
                    ActivityManager.RunningAppProcessInfo.IMPORTANCE_CACHED -> "en segundo plano (sin servicio)"
                    else -> "importancia ${x.importance}"
                }
                log("cierre anterior ${fmt.format(Date(x.timestamp))}: $why · $imp · ${x.description ?: ""}")
            }
        } catch (e: Exception) {
            log("cierres: no se pudieron leer (${e.javaClass.simpleName})")
        }
    }
}
