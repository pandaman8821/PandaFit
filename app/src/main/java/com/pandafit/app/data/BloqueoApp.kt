// ============================================================================
//  Panda Fit - BloqueoApp.kt
//  0.3.3: BLOQUEO CON HUELLA (opcional). Usa el BiometricPrompt del sistema
//  (Android 10+), sin librerias nuevas: acepta huella, cara o el PIN del
//  telefono. Se bloquea al abrir la app y al volver tras 1 minuto fuera.
// ============================================================================
package com.pandafit.app.data

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import com.pandafit.app.ai.Idioma
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object BloqueoApp {
    private const val PREFS = "panda_bloqueo"
    private const val K_ACTIVO = "activo"

    /** Tiempo fuera de la app a partir del cual se vuelve a pedir la huella. */
    const val GRACIA_MS = 60_000L

    private val _bloqueado = MutableStateFlow(false)
    val bloqueado: StateFlow<Boolean> = _bloqueado.asStateFlow()

    @Volatile private var arrancado = false
    @Volatile private var pidiendo = false
    @Volatile private var salidaMs = 0L

    /** Regla pura (con test): bloquear al volver si estuvo fuera >= 1 minuto. */
    fun debeBloquear(activo: Boolean, salidaMs: Long, ahoraMs: Long): Boolean =
        activo && salidaMs > 0L && ahoraMs - salidaMs >= GRACIA_MS

    fun activo(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(K_ACTIVO, false)

    fun activar(ctx: Context, on: Boolean) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(K_ACTIVO, on).apply()
        if (!on) _bloqueado.value = false
    }

    /** Hace falta Android 10+ y un bloqueo de pantalla puesto en el telefono. */
    fun disponible(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
        val km = ctx.getSystemService(KeyguardManager::class.java) ?: return false
        return km.isDeviceSecure
    }

    /** Arranque del proceso: si esta activo, empieza bloqueada. */
    fun alCrear(ctx: Context) {
        if (arrancado) return
        arrancado = true
        if (activo(ctx) && disponible(ctx)) _bloqueado.value = true
    }

    fun alVolver(ctx: Context) {
        if (pidiendo) return
        if (debeBloquear(activo(ctx) && disponible(ctx), salidaMs, System.currentTimeMillis())) _bloqueado.value = true
        salidaMs = 0L
    }

    fun alSalir() {
        if (!pidiendo && !_bloqueado.value) salidaMs = System.currentTimeMillis()
    }

    /** Muestra el dialogo del sistema. onOk se llama al reconocer al usuario. */
    fun pedir(activity: Activity, onOk: () -> Unit = {}) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || pidiendo) return
        val b = BiometricPrompt.Builder(activity)
            .setTitle(Idioma.tr("Desbloquear Panda Fit", "Unlock Panda Fit", "Desbloquear Panda Fit", "Déverrouiller Panda Fit", "Sblocca Panda Fit", "Panda Fit entsperren"))
            .setSubtitle(Idioma.tr("Tus datos de salud están protegidos", "Your health data is protected", "Seus dados de saúde estão protegidos", "Tes données de santé sont protégées", "I tuoi dati di salute sono protetti", "Deine Gesundheitsdaten sind geschützt"))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            b.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL)
        } else {
            @Suppress("DEPRECATION")
            b.setDeviceCredentialAllowed(true)
        }
        pidiendo = true
        runCatching {
            b.build().authenticate(CancellationSignal(), activity.mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    pidiendo = false
                    salidaMs = 0L
                    _bloqueado.value = false
                    onOk()
                }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    pidiendo = false
                }
            })
        }.onFailure { pidiendo = false }
    }
}
