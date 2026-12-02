package ir.roozaneh.app.core.stats

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import java.io.File

/** Renders a shareable report card (PNG) with plain android.graphics and shares it. */
object ReportImage {

    data class Content(
        val title: String,
        val subtitle: String,
        val kpis: List<Pair<String, String>>,
        val bars: List<Int>,
        val insights: List<String>,
        val footer: String,
        val rtl: Boolean
    )

    fun render(c: Content): Bitmap {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bg = Paint().apply { shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), 0xFF2D1B69.toInt(), 0xFF6C5CE7.toInt(), Shader.TileMode.CLAMP) }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)
        val pad = 64f
        val align = if (c.rtl) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL
        var y = pad

        fun text(s: String, size: Float, color: Int, bold: Boolean = false, width: Int = (w - 2 * pad).toInt(), x: Float = pad, alignment: Layout.Alignment = align): Float {
            val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                textSize = size; this.color = color
                typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            }
            val layout = StaticLayout.Builder.obtain(s, 0, s.length, p, width).setAlignment(alignment).build()
            canvas.save(); canvas.translate(x, y); layout.draw(canvas); canvas.restore()
            return layout.height.toFloat()
        }

        y += text(c.title, 64f, 0xFFFFFFFF.toInt(), bold = true) + 8
        y += text(c.subtitle, 34f, 0xCCFFFFFF.toInt()) + 40

        // KPI tiles (2 x 2)
        val tileW = (w - 2 * pad - 24) / 2
        val tileH = 170f
        val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x26FFFFFF }
        c.kpis.take(4).forEachIndexed { i, (label, value) ->
            val col = if (c.rtl) 1 - i % 2 else i % 2
            val left = pad + col * (tileW + 24)
            val top = y + (i / 2) * (tileH + 24)
            canvas.drawRoundRect(RectF(left, top, left + tileW, top + tileH), 32f, 32f, tilePaint)
            val saveY = y
            y = top + 24
            text(value, 60f, 0xFFFFFFFF.toInt(), bold = true, width = (tileW - 48).toInt(), x = left + 24)
            y = top + 108
            text(label, 30f, 0xCCFFFFFF.toInt(), width = (tileW - 48).toInt(), x = left + 24)
            y = saveY
        }
        y += 2 * (tileH + 24) + 16

        // Bars
        val chartH = 260f
        val max = (c.bars.maxOrNull() ?: 0).coerceAtLeast(1)
        val n = c.bars.size.coerceAtLeast(1)
        val slot = (w - 2 * pad) / n
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF55EFC4.toInt() }
        c.bars.forEachIndexed { i, v ->
            val idx = if (c.rtl) n - 1 - i else i
            val bh = (v.toFloat() / max * chartH).coerceAtLeast(6f)
            val left = pad + idx * slot + slot * 0.18f
            canvas.drawRoundRect(RectF(left, y + chartH - bh, left + slot * 0.64f, y + chartH), 10f, 10f, barPaint)
        }
        y += chartH + 48

        c.insights.take(3).forEach { s -> y += text("• $s", 34f, 0xFFFFFFFF.toInt()) + 14 }
        y = h - pad - 40
        text(c.footer, 28f, 0x99FFFFFF.toInt())
        return bmp
    }

    fun share(context: Context, c: Content, chooserTitle: String) {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "roozaneh-report.png")
        file.outputStream().use { render(c).compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
