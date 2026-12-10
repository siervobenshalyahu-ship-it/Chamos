package io.element.android.x

import android.app.Activity
import android.app.Application
import android.app.Dialog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Aviso especial de Chamos: una foto a pantalla completa con música de fondo que aparece sola, sin pedir permiso,
 * encima de lo que la persona esté haciendo dentro de la app (chats, canales, reproductor).
 * Lee aviso/aviso.json del repositorio de Chamos cada 45 s mientras la app está abierta.
 * Se cierra con la X, con el botón de atrás o cuando termina la música. No se puede mostrar con la app cerrada.
 */
@Suppress("DEPRECATION")
object ChamosAviso {
    private const val URL_AVISO = "https://raw.githubusercontent.com/siervobenshalyahu-ship-it/Chamos/main/aviso/aviso.json"
    private const val PREFS = "chamos_aviso"
    private const val CADA_MS = 45_000L

    /** Para que la pantalla de abajo (por ejemplo un reproductor de TV) se pause mientras suena el aviso. */
    @Volatile var alMostrar: (() -> Unit)? = null
    @Volatile var alCerrar: (() -> Unit)? = null

    private class Datos(
        val id: String,
        val repetir: Boolean,
        val texto: String,
        val musica: String,
        val bmp: Bitmap,
    )

    private val h = Handler(Looper.getMainLooper())
    private var iniciado = false
    private var actual: Activity? = null
    private var dialogo: Dialog? = null
    private var musica: MediaPlayer? = null
    private var preparando: MediaPlayer? = null
    private var ocupado = false
    private var notificarAlCerrar = true

    private val ciclo = object : Runnable {
        override fun run() {
            consultar()
            h.postDelayed(this, CADA_MS)
        }
    }

    private val cierreSinMusica = Runnable { cerrar() }

    /** Se llama una sola vez al abrir la app. */
    fun iniciar(app: Application) {
        if (iniciado) return
        iniciado = true
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityResumed(a: Activity) {
                actual = a
                h.removeCallbacks(ciclo)
                h.postDelayed(ciclo, 3000)
            }

            override fun onActivityPaused(a: Activity) {
                if (actual === a) {
                    actual = null
                    h.removeCallbacks(ciclo)
                    cerrar(false)
                }
            }

            override fun onActivityCreated(a: Activity, s: Bundle?) {}
            override fun onActivityStarted(a: Activity) {}
            override fun onActivityStopped(a: Activity) {}
            override fun onActivitySaveInstanceState(a: Activity, s: Bundle) {}
            override fun onActivityDestroyed(a: Activity) {}
        })
    }

    private fun consultar() {
        if (ocupado || dialogo != null) return
        val a = actual ?: return
        ocupado = true
        Thread {
            val datos = try {
                descargar(a)
            } catch (e: Exception) {
                null
            }
            h.post {
                if (datos == null) ocupado = false else preparar(datos)
            }
        }.start()
    }

    /** Devuelve los datos del aviso si hoy toca mostrarlo en este teléfono; si no, null. */
    private fun descargar(a: Activity): Datos? {
        val con = URL("$URL_AVISO?t=${System.currentTimeMillis() / 60000}").openConnection() as HttpURLConnection
        con.connectTimeout = 6000
        con.readTimeout = 6000
        val texto = try {
            if (con.responseCode !in 200..299) return null
            con.inputStream.bufferedReader().use { it.readText() }
        } finally {
            con.disconnect()
        }
        val j = JSONObject(texto)
        if (!j.optBoolean("activo", false)) return null
        val id = j.optString("id", "")
        val foto = j.optString("foto", "")
        if (id.isEmpty() || foto.isEmpty()) return null
        val ahora = System.currentTimeMillis()
        val desde = fecha(j.optString("desde", "")) ?: 0L
        val hasta = fecha(j.optString("hasta", "")) ?: Long.MAX_VALUE
        if (ahora < desde || ahora > hasta) return null
        val repetir = j.optString("repetir", "una_vez") == "siempre"
        val p = a.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!repetir && p.getString("visto", "") == id) return null
        val bmp = bajarFoto(foto) ?: return null
        return Datos(id, repetir, j.optString("texto", ""), j.optString("musica", ""), bmp)
    }

    private fun fecha(s: String): Long? = try {
        if (s.isEmpty()) null else SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).parse(s)?.time
    } catch (e: Exception) {
        null
    }

    private fun bajarFoto(url: String): Bitmap? {
        val con = URL(url).openConnection() as HttpURLConnection
        con.connectTimeout = 8000
        con.readTimeout = 15000
        return try {
            if (con.responseCode !in 200..299) null else con.inputStream.use { BitmapFactory.decodeStream(it) }
        } finally {
            con.disconnect()
        }
    }

    private fun enLlamada(a: Activity): Boolean {
        val m = (a.getSystemService(Context.AUDIO_SERVICE) as AudioManager).mode
        return m == AudioManager.MODE_IN_CALL || m == AudioManager.MODE_IN_COMMUNICATION
    }

    /** Prepara la música y, cuando está lista, muestra foto y sonido a la vez. */
    private fun preparar(d: Datos) {
        val a = actual
        if (a == null || a.isFinishing || enLlamada(a)) {
            ocupado = false
            return
        }
        if (d.musica.isEmpty()) {
            mostrar(a, d, null)
            return
        }
        val mp = MediaPlayer()
        preparando = mp
        try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            mp.setDataSource(d.musica)
            mp.setOnPreparedListener { m ->
                if (preparando !== m) return@setOnPreparedListener
                preparando = null
                val ac = actual
                if (ac == null || ac.isFinishing) {
                    m.release()
                    ocupado = false
                } else {
                    mostrar(ac, d, m)
                }
            }
            mp.setOnErrorListener { m, _, _ ->
                if (dialogo != null) {
                    cerrar()
                } else if (preparando === m) {
                    preparando = null
                    m.release()
                    val ac = actual
                    if (ac != null && !ac.isFinishing) mostrar(ac, d, null) else ocupado = false
                }
                true
            }
            mp.prepareAsync()
            // Si la música tarda demasiado en cargar, se muestra la foto igual.
            h.postDelayed({
                if (preparando === mp && dialogo == null) {
                    preparando = null
                    mp.release()
                    val ac = actual
                    if (ac != null && !ac.isFinishing) mostrar(ac, d, null) else ocupado = false
                }
            }, 20_000L)
        } catch (e: Exception) {
            preparando = null
            mp.release()
            mostrar(a, d, null)
        }
    }

    private fun mostrar(a: Activity, d: Datos, mp: MediaPlayer?) {
        try {
            val dens = a.resources.displayMetrics.density
            val dlg = Dialog(a, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
            val raiz = FrameLayout(a)
            raiz.setBackgroundColor(Color.BLACK)
            // Fondo: la misma foto estirada y oscurecida, para que se llene toda la pantalla sin recortar las caras.
            val fondo = ImageView(a)
            fondo.scaleType = ImageView.ScaleType.CENTER_CROP
            fondo.setImageBitmap(d.bmp)
            fondo.alpha = 0.3f
            raiz.addView(fondo, FrameLayout.LayoutParams(-1, -1))
            val foto = ImageView(a)
            foto.scaleType = ImageView.ScaleType.FIT_CENTER
            foto.setImageBitmap(d.bmp)
            raiz.addView(foto, FrameLayout.LayoutParams(-1, -1))
            if (d.texto.isNotEmpty()) {
                val t = TextView(a)
                t.text = d.texto
                t.setTextColor(Color.WHITE)
                t.textSize = 18f
                t.gravity = Gravity.CENTER
                t.setBackgroundColor(0x99000000.toInt())
                val pad = (14 * dens).toInt()
                t.setPadding(pad, pad, pad, pad)
                raiz.addView(t, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM))
            }
            val x = TextView(a)
            x.text = "✕"
            x.textSize = 24f
            x.setTextColor(Color.WHITE)
            x.gravity = Gravity.CENTER
            x.setBackgroundColor(0x99000000.toInt())
            x.isFocusable = true
            x.isClickable = true
            x.setOnClickListener { cerrar() }
            val lado = (56 * dens).toInt()
            val lp = FrameLayout.LayoutParams(lado, lado, Gravity.TOP or Gravity.END)
            lp.setMargins(0, (24 * dens).toInt(), (16 * dens).toInt(), 0)
            raiz.addView(x, lp)
            dlg.setContentView(raiz)
            dlg.setCancelable(true)
            dlg.setOnDismissListener { liberar() }
            dlg.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            dlg.window?.decorView?.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            dialogo = dlg
            musica = mp
            notificarAlCerrar = true
            mp?.setOnCompletionListener { cerrar() }
            dlg.show()
            x.requestFocus()
            alMostrar?.invoke()
            mp?.start()
            if (mp == null) h.postDelayed(cierreSinMusica, 30_000L)
            if (!d.repetir) {
                a.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit().putString("visto", d.id).apply()
            }
        } catch (e: Exception) {
            liberar()
        }
    }

    private fun cerrar(notificar: Boolean = true) {
        val dlg = dialogo ?: return
        notificarAlCerrar = notificar
        try {
            dlg.dismiss()
        } catch (e: Exception) {
            liberar()
        }
    }

    private fun liberar() {
        h.removeCallbacks(cierreSinMusica)
        try {
            musica?.stop()
        } catch (e: Exception) {
        }
        try {
            musica?.release()
        } catch (e: Exception) {
        }
        musica = null
        val habiaDialogo = dialogo != null
        dialogo = null
        ocupado = false
        if (habiaDialogo && notificarAlCerrar) alCerrar?.invoke()
    }
}
