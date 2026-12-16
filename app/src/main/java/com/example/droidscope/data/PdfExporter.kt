package com.example.droidscope.data

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.droidscope.R
import com.example.droidscope.data.db.ReportEntity
import java.io.File

/** Renders a saved report to an A4 PDF in the app cache and returns a share intent. */
object PdfExporter {
    private const val W = 595; private const val H = 842; private const val M = 48f

    fun export(context: Context, r: ReportEntity): Intent {
        val regular = ResourcesCompat.getFont(context, R.font.inter_regular) ?: Typeface.DEFAULT
        val bold = ResourcesCompat.getFont(context, R.font.inter_bold) ?: Typeface.DEFAULT_BOLD
        val semi = ResourcesCompat.getFont(context, R.font.inter_semibold) ?: Typeface.DEFAULT_BOLD
        fun paint(tf: Typeface, size: Float, color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = tf; textSize = size; this.color = color }
        val title = paint(bold, 22f, 0xFF1A1440.toInt())
        val brand = paint(bold, 12f, 0xFF8655FF.toInt())
        val meta = paint(regular, 10f, 0xFF5E6580.toInt())
        val section = paint(semi, 13f, 0xFF8655FF.toInt())
        val label = paint(regular, 10f, 0xFF5E6580.toInt())
        val value = paint(semi, 10f, 0xFF111629.toInt())
        val rule = Paint().apply { color = 0xFFE3E5EE.toInt(); strokeWidth = 1f }

        val doc = PdfDocument()
        var pageNo = 0
        var page: PdfDocument.Page? = null
        var y = 0f
        fun newPage() {
            page?.let(doc::finishPage)
            page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, ++pageNo).create())
            y = M
            page!!.canvas.drawText("DroidScope", M, y, brand)
            page!!.canvas.drawText("Page $pageNo", W - M - meta.measureText("Page $pageNo"), y, meta)
            y += 24f
        }
        fun ensure(space: Float) { if (y + space > H - M) newPage() }

        newPage()
        val c = { page!!.canvas }
        c().drawText(r.type.title, M, y + 10f, title); y += 30f
        c().drawText("${r.deviceName}  ·  ${ReportGenerator.formatDate(r.createdAt)}", M, y, meta); y += 16f
        c().drawText(r.summary, M, y, meta); y += 24f

        val valueX = M + 190f
        val maxValueW = W - M - valueX
        ReportGenerator.decode(r.contentJson).forEach { sec ->
            ensure(40f)
            c().drawText(sec.title, M, y, section); y += 8f
            c().drawLine(M, y, W - M, y, rule); y += 16f
            sec.rows.forEach { (k, v) ->
                val lines = wrap(v, value, maxValueW)
                ensure(14f * lines.size + 4f)
                c().drawText(k, M, y, label)
                lines.forEach { line -> c().drawText(line, valueX, y, value); y += 14f }
                y += 2f
            }
            y += 12f
        }
        ensure(30f)
        c().drawText("Values were read from Android APIs at the time shown. \"Unavailable\" means the device doesn't expose that reading.", M, y, meta)
        page?.let(doc::finishPage)

        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, "DroidScope-${r.type.name.lowercase()}-${r.id}.pdf")
        file.outputStream().use(doc::writeTo)
        doc.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        return Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, r.type.title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }, "Export PDF")
    }

    private fun wrap(text: String, p: Paint, maxW: Float): List<String> = text.split('\n').flatMap { para ->
        val out = mutableListOf<String>(); var line = ""
        para.split(' ').forEach { word ->
            val t = if (line.isEmpty()) word else "$line $word"
            if (p.measureText(t) <= maxW) line = t
            else { if (line.isNotEmpty()) out += line; line = word
                while (p.measureText(line) > maxW && line.length > 1) { // hard-break very long tokens
                    val n = p.breakText(line, true, maxW, null); out += line.take(n); line = line.drop(n)
                }
            }
        }
        out + line
    }
}
