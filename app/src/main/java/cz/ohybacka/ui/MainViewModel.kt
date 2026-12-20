package cz.ohybacka.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.print.PrintAttributes
import android.print.PrintManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cz.ohybacka.geo.CalcResult
import cz.ohybacka.geo.ElbowParams
import cz.ohybacka.geo.PrintMode
import cz.ohybacka.geo.ProfType
import cz.ohybacka.geo.TeeParams
import cz.ohybacka.pdf.PdfExport
import cz.ohybacka.pdf.PdfFileAdapter
import cz.ohybacka.update.UpdateInfo
import cz.ohybacka.update.Updater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("ohybacka", Context.MODE_PRIVATE)

    /** Textová pole (klíč -> hodnota), aby šlo psát i desetinnou čárku. */
    val fields = mutableStateMapOf<String, String>()
    var elbowProf by mutableStateOf(ProfType.KRUH)
    var elbowMode by mutableStateOf(PrintMode.FULL)
    var teeMainRound by mutableStateOf(true)
    var teeProf by mutableStateOf(ProfType.KRUH)
    var teeMode by mutableStateOf(PrintMode.FULL)

    var update by mutableStateOf<UpdateInfo?>(null)
    var updateProgress by mutableStateOf<Float?>(null)
    var updateError by mutableStateOf<String?>(null)
    var checking by mutableStateOf(false)
    var lastCheckMsg by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false)
    var themeMode by mutableStateOf(0)
    var message by mutableStateOf<String?>(null)

    private val defaults = mapOf(
        "k-a" to "130", "k-b" to "60", "k-uhel" to "90", "k-n" to "3", "k-r" to "130", "k-t" to "40",
        "t-ha" to "130", "t-hb" to "100", "t-oa" to "100", "t-ob" to "60", "t-uhel" to "90", "t-l" to "40",
    )

    init {
        for ((k, v) in defaults) fields[k] = prefs.getString(k, v) ?: v
        elbowProf = ProfType.entries.getOrElse(prefs.getInt("k-prof", 0)) { ProfType.KRUH }
        teeProf = ProfType.entries.getOrElse(prefs.getInt("t-oprof", 0)) { ProfType.KRUH }
        elbowMode = PrintMode.entries.getOrElse(prefs.getInt("k-tisk", 0)) { PrintMode.FULL }
        teeMode = PrintMode.entries.getOrElse(prefs.getInt("t-tisk", 0)) { PrintMode.FULL }
        teeMainRound = prefs.getBoolean("t-hkruh", true)
        themeMode = prefs.getInt("theme", 0)
        checkUpdate(silent = true)
    }

    fun set(key: String, vIn: String) {
        // úhel ohybu nejvýš 180°, úhel odbočky nejvýš 90°
        val max = when (key) { "k-uhel" -> 180.0; "t-uhel" -> 90.0; else -> null }
        val v = if (max != null && (vIn.replace(',', '.').toDoubleOrNull() ?: 0.0) > max) max.toInt().toString() else vIn
        fields[key] = v
        prefs.edit().putString(key, v).apply()
    }

    fun save() {
        prefs.edit().putInt("k-prof", elbowProf.ordinal).putInt("t-oprof", teeProf.ordinal)
            .putInt("k-tisk", elbowMode.ordinal).putInt("t-tisk", teeMode.ordinal).putBoolean("t-hkruh", teeMainRound).putInt("theme", themeMode).apply()
    }

    fun num(key: String): Double = fields[key]?.replace(',', '.')?.trim()?.toDoubleOrNull() ?: (defaults[key]?.toDouble() ?: 0.0)

    fun elbowParams() = ElbowParams(
        elbowProf, num("k-a").coerceAtLeast(1.0), num("k-b").coerceAtLeast(1.0), num("k-uhel").coerceIn(0.5, 180.0),
        num("k-n").toInt().coerceIn(1, 20), num("k-r").coerceAtLeast(0.0), num("k-t").coerceAtLeast(0.0), elbowMode,
    )

    fun teeParams() = TeeParams(
        teeMainRound, num("t-ha").coerceAtLeast(1.0), num("t-hb").coerceAtLeast(1.0), teeProf,
        num("t-oa").coerceAtLeast(1.0), num("t-ob").coerceAtLeast(1.0), num("t-uhel").coerceIn(15.0, 90.0),
        num("t-l").coerceAtLeast(0.0), teeMode,
    )

    private suspend fun makePdf(res: CalcResult): File = withContext(Dispatchers.Default) {
        val dir = File(getApplication<Application>().cacheDir, "pdf").apply { mkdirs() }
        val name = if (res.title.startsWith("T")) "ohybacka-t-spoj.pdf" else "ohybacka-koleno.pdf"
        File(dir, name).also { PdfExport.write(res, it) }
    }

    fun print(ctx: Context, res: CalcResult) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            try {
                val f = makePdf(res)
                val pm = ctx.getSystemService(Context.PRINT_SERVICE) as PrintManager
                pm.print("Ohýbačka – ${res.title}", PdfFileAdapter(f, f.name),
                    PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build())
            } catch (e: Exception) {
                message = "Tisk se nepodařil: ${e.message}"
            } finally { busy = false }
        }
    }

    fun sharePdf(ctx: Context, res: CalcResult) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            try {
                val f = makePdf(res)
                val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"; putExtra(Intent.EXTRA_STREAM, uri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                ctx.startActivity(Intent.createChooser(send, "Uložit nebo poslat PDF"))
            } catch (e: Exception) {
                message = "PDF se nepodařilo vytvořit: ${e.message}"
            } finally { busy = false }
        }
    }

    fun checkUpdate(silent: Boolean) {
        if (checking) return
        checking = true
        viewModelScope.launch {
            val r = runCatching { withContext(Dispatchers.IO) { Updater.check() } }
            checking = false
            r.onSuccess {
                update = it
                if (!silent) lastCheckMsg = if (it == null) "Máš nejnovější verzi." else null
            }.onFailure { if (!silent) lastCheckMsg = "Kontrola se nepodařila, zkontroluj připojení k internetu." }
        }
    }

    fun startUpdate(ctx: Context) {
        val info = update ?: return
        if (!Updater.canInstall(ctx)) { Updater.openInstallPermission(ctx); return }
        if (updateProgress != null) return
        updateProgress = 0f
        updateError = null
        viewModelScope.launch {
            val r = runCatching { withContext(Dispatchers.IO) { Updater.download(ctx, info) { p -> viewModelScope.launch { updateProgress = p } } } }
            updateProgress = null
            r.onSuccess { Updater.install(ctx, it) }.onFailure { updateError = "Stažení se nepodařilo: ${it.message}" }
        }
    }
}
