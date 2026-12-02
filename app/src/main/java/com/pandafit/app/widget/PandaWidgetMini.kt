// ============================================================================
//  Panda Fit - PandaWidgetMini.kt
//  0.2.4: WIDGET PEQUENO 2x1: pasos de hoy, barra de la meta y boton "+1 vaso".
//  Los datos los calcula PandaWidget.actualizarDesdeApp (una sola fuente) y el
//  boton de agua reutiliza la accion ACCION_AGUA de PandaWidget.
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
import com.pandafit.app.R
import java.text.NumberFormat

class PandaWidgetMini : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        PandaWidget.actualizarDesdeApp(context)
    }

    companion object {
        fun actualizar(context: Context, pasos: Int, meta: Int, vasos: Int, metaAgua: Int) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, PandaWidgetMini::class.java))
            if (ids.isEmpty()) return
            val nf = NumberFormat.getIntegerInstance()
            val vistas = RemoteViews(context.packageName, R.layout.widget_pandafit_mini).apply {
                setTextViewText(R.id.widget_mini_steps, if (pasos > 0) nf.format(pasos) else "--")
                setProgressBar(
                    R.id.widget_mini_progress, 100,
                    if (meta > 0) (pasos.toLong() * 100 / meta).toInt().coerceIn(0, 100) else 0, false
                )
                setTextViewText(R.id.widget_mini_water, context.getString(R.string.widget_water, vasos, metaAgua))
                val abrir = PendingIntent.getActivity(
                    context, 2,
                    Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                setOnClickPendingIntent(R.id.widget_mini_root, abrir)
                val agua = PendingIntent.getBroadcast(
                    context, 3,
                    Intent(context, PandaWidget::class.java).setAction(PandaWidget.ACCION_AGUA),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                setOnClickPendingIntent(R.id.widget_mini_add_water, agua)
            }
            manager.updateAppWidget(ids, vistas)
        }
    }
}
