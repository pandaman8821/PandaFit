// ============================================================================
//  Panda Fit - PandaWidget.kt
//  WIDGET DE PANTALLA DE INICIO (v22): pasos de hoy, barra de la meta, agua y
//  racha, sin abrir la app. Al tocarlo se abre Panda Fit.
//  0.2.1: tambien el sueno de anoche y un boton "+1 vaso" de agua que lo
//  apunta sin abrir la app.
//  Lo actualizan el servicio en segundo plano y la app cada minuto; el sistema
//  ademas lo refresca cada 30 min (updatePeriodMillis).
// ============================================================================
package com.pandafit.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.pandafit.app.MainActivity
import com.pandafit.app.PandaFitApplication
import com.pandafit.app.R
import com.pandafit.app.data.Racha
import com.pandafit.app.data.ResumenDia
import java.text.NumberFormat
import java.time.LocalDate

class PandaWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        actualizarDesdeApp(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACCION_AGUA) {
            runCatching {
                val app = context.applicationContext as? PandaFitApplication ?: return
                app.dayLog.cambiarAgua(1)
                actualizarDesdeApp(context)
                // 0.2.2: si venia del aviso de agua, el aviso se cierra.
                androidx.core.app.NotificationManagerCompat.from(context)
                    .cancel(com.pandafit.app.data.AvisosActividad.ID_AGUA)
            }
        }
    }

    companion object {
        /** 0.2.1: boton "+1 vaso" del widget. */
        const val ACCION_AGUA = "com.pandafit.app.widget.AGUA"

        /**
         * Minutos dormidos de anoche: la noche guardada hoy o, si aun no hay,
         * la de ayer (como mucho). null si no hay datos. Funcion pura.
         */
        fun suenoAnoche(dias: List<ResumenDia>, hoy: LocalDate = LocalDate.now()): Int? {
            val claves = listOf(hoy.toString(), hoy.minusDays(1).toString())
            return claves.firstNotNullOfOrNull { k ->
                dias.firstOrNull { it.fecha == k }?.sueno?.dormidoMin?.takeIf { it > 0 }
            }
        }

        /** Lee los datos de la app (pasos medidos, agua, sueno, racha) y pinta los widgets. */
        fun actualizarDesdeApp(context: Context) {
            runCatching {
                val app = context.applicationContext as? PandaFitApplication ?: return
                val pasos = maxOf(app.phoneSteps.pasosHoy.value, app.bleManager.stepsFromBand.value ?: 0)
                val meta = app.preferences.stepGoal
                val log = app.dayLog.estado.value
                val racha = Racha.calcular(app.preferences.cachedHistory.days, meta)
                val sueno = app.bleManager.sleepFromBand.value?.dormidoMin?.takeIf { it > 0 }
                    ?: suenoAnoche(app.archivo.dias.value)
                // 0.2.10: comidas y balance de hoy (solo version completa).
                val comida = if (com.pandafit.app.servicios.ServiciosSabor.LIBRE) null else {
                    val b = app.balanceHoy()
                    lineaComida(b.comido, b.balance)
                }
                actualizar(context, pasos, meta, log.vasosAgua, app.preferences.waterGoalGlasses, racha, sueno, comida)
                // 0.2.4: tambien el widget pequeno 2x1.
                PandaWidgetMini.actualizar(context, pasos, meta, log.vasosAgua, app.preferences.waterGoalGlasses)
            }
        }

        /** 0.2.10: texto de la linea de comidas del widget. null = no mostrar. Funcion pura. */
        fun lineaComida(comido: Int, balance: Int): String? {
            if (comido <= 0) return null
            val nf = NumberFormat.getIntegerInstance()
            return com.pandafit.app.ai.Idioma.tr("Comido", "Eaten", "Comido", "Mangé", "Mangiato", "Gegessen") + " " +
                nf.format(comido) + " kcal · " +
                com.pandafit.app.ai.Idioma.tr("balance", "balance", "saldo", "bilan", "bilancio", "Bilanz") + " " +
                (if (balance > 0) "+" else "") + nf.format(balance)
        }

        fun actualizar(context: Context, pasos: Int, meta: Int, vasos: Int, metaAgua: Int, racha: Int, suenoMin: Int? = null, comida: String? = null) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, PandaWidget::class.java))
            if (ids.isEmpty()) return
            val nf = NumberFormat.getIntegerInstance()
            val vistas = RemoteViews(context.packageName, R.layout.widget_pandafit).apply {
                setTextViewText(R.id.widget_steps, if (pasos > 0) nf.format(pasos) else "--")
                setTextViewText(R.id.widget_goal, context.getString(R.string.widget_goal, nf.format(meta)))
                setProgressBar(R.id.widget_progress, 100, if (meta > 0) (pasos * 100 / meta).coerceIn(0, 100) else 0, false)
                setTextViewText(R.id.widget_water, context.getString(R.string.widget_water, vasos, metaAgua))
                setTextViewText(
                    R.id.widget_streak,
                    if (racha > 0) context.resources.getQuantityString(R.plurals.home_streak, racha, racha) else ""
                )
                setTextViewText(
                    R.id.widget_sleep,
                    if (suenoMin != null) context.getString(R.string.widget_sleep, suenoMin / 60, suenoMin % 60)
                    else context.getString(R.string.widget_sleep_none)
                )
                setTextViewText(R.id.widget_food, comida ?: "")
                setViewVisibility(R.id.widget_food, if (comida != null) android.view.View.VISIBLE else android.view.View.GONE)
                val abrir = PendingIntent.getActivity(
                    context, 0,
                    Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                setOnClickPendingIntent(R.id.widget_root, abrir)
                val agua = PendingIntent.getBroadcast(
                    context, 1,
                    Intent(context, PandaWidget::class.java).setAction(ACCION_AGUA),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                setOnClickPendingIntent(R.id.widget_add_water, agua)
            }
            manager.updateAppWidget(ids, vistas)
        }
    }
}
