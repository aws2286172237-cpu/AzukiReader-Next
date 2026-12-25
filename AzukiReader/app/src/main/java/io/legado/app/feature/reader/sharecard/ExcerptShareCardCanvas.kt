package io.legado.app.feature.reader.sharecard

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import io.legado.app.constant.AppConst
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val CARD_WIDTH = 1080

fun renderExcerptCardBitmap(
    payload: ExcerptSharePayload,
    template: ExcerptShareTemplate,
    palette: ExcerptCardPalette,
    font: ExcerptCardFont,
): Bitmap {
    return when (template.layout) {
        ExcerptTemplateLayout.HANDHELD_ACHIEVEMENT -> renderHandheldCard(payload, template, palette, font)
        ExcerptTemplateLayout.POSTAGE_STAMP -> renderStampCard(payload, template, palette, font)
        ExcerptTemplateLayout.EXCERPT_CARD -> renderMinimalistExcerptCard(payload, template, palette, font)
        ExcerptTemplateLayout.MOON_PHASE -> renderMoonPhaseCard(payload, template, palette, font)
        ExcerptTemplateLayout.WEREAD_STYLE,
        ExcerptTemplateLayout.HTML_CUSTOM -> renderWeReadCard(payload, template, palette, font)
    }
}

private fun formatPlaceholders(raw: String, payload: ExcerptSharePayload): String {
    val book = payload.bookName.ifBlank { "未知书名" }
    val author = payload.author.ifBlank { "佚名" }
    val chapter = payload.chapterTitle.ifBlank { "第 ${payload.chapterIndex + 1} 章" }
    val progress = String.format(Locale.US, "%.1f%%", payload.progressPercent)
    return raw
        .replace("{book}", book)
        .replace("{author}", author)
        .replace("{chapter}", chapter)
        .replace("{date}", payload.formattedDate)
        .replace("{progress}", progress)
}

private fun createTextPaint(
    color: Int,
    textSize: Float,
    font: ExcerptCardFont,
    bold: Boolean = false,
): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
    this.color = color
    this.textSize = textSize
    this.typeface = font.resolveTypeface(bold)
}

private fun buildStaticLayout(
    text: String,
    paint: TextPaint,
    width: Int,
    alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL,
    spacingMult: Float = 1.42f,
    spacingAdd: Float = 4f,
): StaticLayout =
    StaticLayout.Builder.obtain(text, 0, text.length, paint, max(60, width))
        .setAlignment(alignment)
        .setLineSpacing(spacingAdd, spacingMult)
        .setIncludePad(false)
        .build()

private fun StaticLayout.drawAt(canvas: Canvas, x: Float, y: Float) {
    canvas.save()
    canvas.translate(x, y)
    draw(canvas)
    canvas.restore()
}

private fun withAlpha(color: Int, alphaFraction: Float): Int {
    val alpha = (alphaFraction.coerceIn(0f, 1f) * 255).roundToInt()
    return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
}

private fun renderHandheldCard(
    payload: ExcerptSharePayload,
    template: ExcerptShareTemplate,
    palette: ExcerptCardPalette,
    font: ExcerptCardFont,
): Bitmap {
    val outerPad = 54f
    val shellLeft = outerPad
    val shellRight = CARD_WIDTH - outerPad
    val shellWidth = shellRight - shellLeft

    val bezelSidePad = 48f
    val bezelLeft = shellLeft + bezelSidePad
    val bezelRight = shellRight - bezelSidePad
    val screenPad = 36f
    val screenLeft = bezelLeft + screenPad
    val screenRight = bezelRight - screenPad
    val contentWidth = (screenRight - screenLeft - 56f).toInt()

    val quotePaint = createTextPaint(palette.primaryText, 38f, font)
    val notePaint = createTextPaint(palette.secondaryText, 30f, font)
    val normalizedQuote = payload.quote.trim().ifBlank { "无摘录内容" }
    val quoteLayout = buildStaticLayout(normalizedQuote, quotePaint, contentWidth, spacingMult = 1.48f)
    val noteText = payload.note.trim()
    val noteLayout = if (noteText.isNotEmpty()) {
        buildStaticLayout("批注：$noteText", notePaint, contentWidth - 28, spacingMult = 1.35f)
    } else null

    val quoteBlockHeight = max(170, quoteLayout.height)
    val noteBlockHeight = noteLayout?.let { it.height + 36 } ?: 0
    val achievementBoxHeight = 190f
    val screenTop = outerPad + 86f
    val screenInnerHeight = 120f + quoteBlockHeight + noteBlockHeight + 56f + achievementBoxHeight + 76f
    val bezelBottom = screenTop + 68f + screenInnerHeight + 34f
    val controlsHeight = 250f
    val shellBottom = bezelBottom + controlsHeight
    val totalHeight = (shellBottom + outerPad).roundToInt().coerceAtLeast(1340)

    val bitmap = Bitmap.createBitmap(CARD_WIDTH, totalHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(palette.outerBg)

    // Outer handheld shell with asymmetric retro bottom-right radius
    val shellRect = RectF(shellLeft, outerPad, shellRight, shellBottom)
    val shellRadii = floatArrayOf(
        46f, 46f,
        46f, 46f,
        118f, 118f,
        46f, 46f,
    )
    val shellPath = Path().apply { addRoundRect(shellRect, shellRadii, Path.Direction.CW) }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 6f
        color = palette.borderColor
    }
    fillPaint.color = palette.shellBg
    canvas.drawPath(shellPath, fillPaint)
    canvas.drawPath(shellPath, strokePaint)

    // Top bar labels above screen bezel
    val monoSmall = createTextPaint(withAlpha(palette.primaryText, 0.55f), 22f, ExcerptCardFont.MONOSPACE, bold = true)
    canvas.drawText("◁ OFF · ON ▷", bezelLeft + 4f, outerPad + 54f, monoSmall)
    val headerLabel = formatPlaceholders(template.headerText, payload).uppercase(Locale.US)
    val headerMeasure = monoSmall.measureText(headerLabel)
    canvas.drawText(headerLabel, bezelRight - headerMeasure - 4f, outerPad + 54f, monoSmall)

    // Dark bezel frame
    val bezelRect = RectF(bezelLeft, screenTop, bezelRight, bezelBottom)
    fillPaint.color = Color.parseColor("#353942")
    canvas.drawRoundRect(bezelRect, 28f, 28f, fillPaint)
    strokePaint.strokeWidth = 4f
    canvas.drawRoundRect(bezelRect, 28f, 28f, strokePaint)

    // Battery LED & bezel tagline
    fillPaint.color = Color.parseColor("#C94747")
    canvas.drawCircle(bezelLeft + 34f, screenTop + 34f, 7f, fillPaint)
    val bezelLabelPaint = createTextPaint(Color.parseColor("#B9C0CB"), 20f, ExcerptCardFont.MONOSPACE, bold = true)
    canvas.drawText("BATTERY", bezelLeft + 52f, screenTop + 41f, bezelLabelPaint)
    val rightBezelText = "AZUKI MATRIX · READING LOG"
    canvas.drawText(
        rightBezelText,
        bezelRight - bezelLabelPaint.measureText(rightBezelText) - 24f,
        screenTop + 41f,
        bezelLabelPaint,
    )

    // LCD Screen background + fine grid
    val lcdRect = RectF(screenLeft, screenTop + 68f, screenRight, bezelBottom - 34f)
    fillPaint.color = palette.cardBg
    canvas.drawRoundRect(lcdRect, 14f, 14f, fillPaint)

    canvas.save()
    val lcdClip = Path().apply { addRoundRect(lcdRect, 14f, 14f, Path.Direction.CW) }
    canvas.clipPath(lcdClip)
    val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = withAlpha(palette.primaryText, 0.06f)
        strokeWidth = 1.5f
    }
    var gx = lcdRect.left + 20f
    while (gx < lcdRect.right) {
        canvas.drawLine(gx, lcdRect.top, gx, lcdRect.bottom, gridPaint)
        gx += 20f
    }
    var gy = lcdRect.top + 20f
    while (gy < lcdRect.bottom) {
        canvas.drawLine(lcdRect.left, gy, lcdRect.right, gy, gridPaint)
        gy += 20f
    }

    val contentLeft = lcdRect.left + 28f
    val contentRight = lcdRect.right - 28f
    var cursorY = lcdRect.top + 48f

    // Player & progress bar row
    val statusPaint = createTextPaint(palette.primaryText, 24f, ExcerptCardFont.MONOSPACE, bold = true)
    canvas.drawText("P1 · 读者", contentLeft, cursorY, statusPaint)
    val pctText = String.format(Locale.US, "%.1f%%", payload.progressPercent)
    val pctWidth = statusPaint.measureText(pctText)
    canvas.drawText(pctText, contentRight - pctWidth, cursorY, statusPaint)

    val barRight = contentRight - pctWidth - 18f
    val barLeft = barRight - 140f
    val barRect = RectF(barLeft, cursorY - 18f, barRight, cursorY)
    val barStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
        color = palette.primaryText
    }
    canvas.drawRect(barRect, barStroke)
    val filledWidth = ((barRect.width() - 6f) * (payload.progressPercent / 100f)).coerceAtLeast(10f)
    fillPaint.color = palette.secondaryAccent
    canvas.drawRect(barRect.left + 3f, barRect.top + 3f, barRect.left + 3f + filledWidth, barRect.bottom - 3f, fillPaint)

    val progLabel = "PROG"
    canvas.drawText(progLabel, barLeft - statusPaint.measureText(progLabel) - 12f, cursorY, statusPaint)

    cursorY += 26f
    val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = withAlpha(palette.primaryText, 0.35f)
        strokeWidth = 2.5f
        pathEffect = DashPathEffect(floatArrayOf(10f, 8f), 0f)
    }
    canvas.drawLine(contentLeft, cursorY, contentRight, cursorY, dashPaint)

    cursorY += 28f
    val chapterTitle = payload.chapterTitle.ifBlank { "第 ${payload.chapterIndex + 1} 章" }
    val chapterHintPaint = createTextPaint(palette.secondaryText, 23f, font, bold = true)
    canvas.drawText("▶ $chapterTitle", contentLeft, cursorY, chapterHintPaint)

    cursorY += 28f
    quoteLayout.drawAt(canvas, contentLeft + 6f, cursorY)
    cursorY += quoteBlockHeight + 22f

    if (noteLayout != null) {
        val noteBox = RectF(contentLeft, cursorY, contentRight, cursorY + noteLayout.height + 24f)
        fillPaint.color = withAlpha(palette.innerBoxBg, 0.85f)
        canvas.drawRoundRect(noteBox, 10f, 10f, fillPaint)
        noteLayout.drawAt(canvas, contentLeft + 14f, cursorY + 12f)
        cursorY += noteLayout.height + 42f
    }

    // Achievement unlocked card
    val badgeTop = cursorY
    val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2A2E33") }
    val pillRect = RectF(contentLeft, badgeTop, contentLeft + 340f, badgeTop + 42f)
    canvas.drawRect(pillRect, pillPaint)
    val pillTextPaint = createTextPaint(Color.WHITE, 21f, ExcerptCardFont.MONOSPACE, bold = true)
    canvas.drawText("★ ACHIEVEMENT UNLOCKED", pillRect.left + 14f, pillRect.top + 28f, pillTextPaint)

    val lvPaint = createTextPaint(palette.secondaryText, 21f, ExcerptCardFont.MONOSPACE, bold = true)
    val lvText = "LV.${max(1, payload.chapterIndex + 1)} · EXP"
    canvas.drawText(lvText, contentRight - lvPaint.measureText(lvText), badgeTop + 28f, lvPaint)

    val achBox = RectF(contentLeft, badgeTop + 42f, contentRight, badgeTop + achievementBoxHeight)
    fillPaint.color = palette.innerBoxBg
    canvas.drawRect(achBox, fillPaint)
    strokePaint.strokeWidth = 2.5f
    strokePaint.color = palette.borderColor
    canvas.drawRect(achBox, strokePaint)

    // Simple crisp trophy icon on left inside achievement box
    val trophyCx = achBox.left + 58f
    val trophyCy = achBox.centerY()
    fillPaint.color = palette.primaryText
    canvas.drawRoundRect(RectF(trophyCx - 18f, trophyCy - 24f, trophyCx + 18f, trophyCy + 2f), 6f, 6f, fillPaint)
    canvas.drawRect(trophyCx - 5f, trophyCy + 2f, trophyCx + 5f, trophyCy + 18f, fillPaint)
    canvas.drawRect(trophyCx - 16f, trophyCy + 18f, trophyCx + 16f, trophyCy + 25f, fillPaint)

    val achTitlePaint = createTextPaint(palette.primaryText, 28f, font, bold = true)
    val badgeTitle = formatPlaceholders(template.badgeText, payload)
    canvas.drawText(badgeTitle, achBox.left + 106f, achBox.top + 56f, achTitlePaint)
    val achSubPaint = createTextPaint(palette.secondaryText, 23f, font)
    val subLine = buildStaticLayout(
        "共摘录 ${normalizedQuote.length} 字 · 已存档至阅读手记",
        achSubPaint,
        (achBox.width() - 126f).toInt(),
        spacingMult = 1.25f,
    )
    subLine.drawAt(canvas, achBox.left + 106f, achBox.top + 74f)

    // LCD Footer
    val lcdFooterY = lcdRect.bottom - 26f
    val footerPaint = createTextPaint(palette.secondaryText, 24f, font)
    val footerStr = template.formatFooter(payload)
    canvas.drawText(footerStr, contentLeft, lcdFooterY, footerPaint)
    val dateWidth = footerPaint.measureText(payload.formattedDate)
    canvas.drawText(payload.formattedDate, contentRight - dateWidth, lcdFooterY, footerPaint)
    canvas.restore()

    // Bottom handheld physical controls
    val ctrlCenterY = bezelBottom + controlsHeight * 0.48f
    // D-pad on left
    val dpadCx = bezelLeft + 92f
    val dpadCy = ctrlCenterY
    fillPaint.color = Color.parseColor("#2E3138")
    canvas.drawRoundRect(RectF(dpadCx - 22f, dpadCy - 66f, dpadCx + 22f, dpadCy + 66f), 10f, 10f, fillPaint)
    canvas.drawRoundRect(RectF(dpadCx - 66f, dpadCy - 22f, dpadCx + 66f, dpadCy + 22f), 10f, 10f, fillPaint)
    fillPaint.color = Color.parseColor("#212429")
    canvas.drawCircle(dpadCx, dpadCy, 14f, fillPaint)

    // Start / Select tilted pills in middle
    val midX = shellRect.centerX()
    fillPaint.color = Color.parseColor("#6E747E")
    strokePaint.strokeWidth = 2.5f
    strokePaint.color = palette.borderColor
    for (offset in listOf(-40f, 34f)) {
        canvas.save()
        canvas.translate(midX + offset, ctrlCenterY + 34f)
        canvas.rotate(-22f)
        val pRect = RectF(-24f, -7f, 24f, 7f)
        canvas.drawRoundRect(pRect, 7f, 7f, fillPaint)
        canvas.drawRoundRect(pRect, 7f, 7f, strokePaint)
        canvas.restore()
    }

    // A / B circular buttons on right
    val btnLabelPaint = createTextPaint(Color.WHITE, 20f, ExcerptCardFont.MONOSPACE, bold = true)
    val bCx = bezelRight - 134f
    val bCy = ctrlCenterY + 24f
    val aCx = bezelRight - 48f
    val aCy = ctrlCenterY - 12f
    fillPaint.color = palette.accentColor
    canvas.drawCircle(bCx, bCy, 30f, fillPaint)
    canvas.drawCircle(bCx, bCy, 30f, strokePaint)
    canvas.drawText("B", bCx - 7f, bCy + 7f, btnLabelPaint)
    canvas.drawCircle(aCx, aCy, 30f, fillPaint)
    canvas.drawCircle(aCx, aCy, 30f, strokePaint)
    canvas.drawText("A", aCx - 7f, aCy + 7f, btnLabelPaint)

    return bitmap
}

private fun renderStampCard(
    payload: ExcerptSharePayload,
    template: ExcerptShareTemplate,
    palette: ExcerptCardPalette,
    font: ExcerptCardFont,
): Bitmap {
    val margin = 76f
    val contentPad = 76f
    val innerWidth = (CARD_WIDTH - margin * 2 - contentPad * 2).toInt()
    val quotePaint = createTextPaint(palette.primaryText, 40f, font)
    val notePaint = createTextPaint(palette.secondaryText, 30f, font)

    val normalizedQuote = payload.quote.trim().ifBlank { "无摘录内容" }
    val quoteLayout = buildStaticLayout(normalizedQuote, quotePaint, innerWidth, spacingMult = 1.52f)
    val noteText = payload.note.trim()
    val noteLayout = if (noteText.isNotEmpty()) {
        buildStaticLayout("“ $noteText ”", notePaint, innerWidth, spacingMult = 1.4f)
    } else null

    val totalHeight = (margin * 2 + 230f + quoteLayout.height + (noteLayout?.let { it.height + 54f } ?: 0f) + 170f)
        .roundToInt()
        .coerceAtLeast(1080)

    val bitmap = Bitmap.createBitmap(CARD_WIDTH, totalHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(palette.outerBg)

    val stampRect = RectF(margin, margin, CARD_WIDTH - margin, totalHeight - margin)
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.cardBg }
    canvas.drawRect(stampRect, cardPaint)

    // Perforated scalloped edge punch-outs around perimeter
    val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.outerBg }
    val holeRadius = 11f
    val step = 38f
    var x = stampRect.left + step / 2
    while (x < stampRect.right - 8f) {
        canvas.drawCircle(x, stampRect.top, holeRadius, holePaint)
        canvas.drawCircle(x, stampRect.bottom, holeRadius, holePaint)
        x += step
    }
    var y = stampRect.top + step / 2
    while (y < stampRect.bottom - 8f) {
        canvas.drawCircle(stampRect.left, y, holeRadius, holePaint)
        canvas.drawCircle(stampRect.right, y, holeRadius, holePaint)
        y += step
    }

    // Inner postal border
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = withAlpha(palette.accentColor, 0.45f)
    }
    val innerRect = RectF(stampRect.left + 36f, stampRect.top + 36f, stampRect.right - 36f, stampRect.bottom - 36f)
    canvas.drawRect(innerRect, borderPaint)

    val contentLeft = stampRect.left + contentPad
    val headerPaint = createTextPaint(palette.accentColor, 26f, ExcerptCardFont.MONOSPACE, bold = true)
    val badgePaint = createTextPaint(palette.secondaryText, 24f, ExcerptCardFont.MONOSPACE)
    canvas.drawText(formatPlaceholders(template.headerText, payload), contentLeft, innerRect.top + 68f, headerPaint)
    canvas.drawText(formatPlaceholders(template.badgeText, payload), contentLeft, innerRect.top + 104f, badgePaint)

    // Circular postmark badge top-right
    val sealCx = innerRect.right - 96f
    val sealCy = innerRect.top + 92f
    val sealPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = withAlpha(palette.accentColor, 0.65f)
    }
    canvas.drawCircle(sealCx, sealCy, 56f, sealPaint)
    canvas.drawCircle(sealCx, sealCy, 44f, sealPaint)
    val sealText = createTextPaint(withAlpha(palette.accentColor, 0.78f), 17f, ExcerptCardFont.MONOSPACE, bold = true)
    val shortDate = payload.formattedDate.takeLast(5)
    canvas.drawText("POST", sealCx - 24f, sealCy - 4f, sealText)
    canvas.drawText(shortDate, sealCx - 28f, sealCy + 20f, sealText)

    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = withAlpha(palette.borderColor, 0.18f)
        strokeWidth = 2f
    }
    val quoteTop = innerRect.top + 160f
    canvas.drawLine(contentLeft, quoteTop - 22f, stampRect.right - contentPad, quoteTop - 22f, dividerPaint)
    quoteLayout.drawAt(canvas, contentLeft, quoteTop + 16f)

    var nextY = quoteTop + 16f + quoteLayout.height + 42f
    if (noteLayout != null) {
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accentColor }
        canvas.drawRect(contentLeft, nextY, contentLeft + 6f, nextY + noteLayout.height, barPaint)
        noteLayout.drawAt(canvas, contentLeft + 24f, nextY)
    }

    val footerPaint = createTextPaint(palette.secondaryText, 27f, font, bold = true)
    val footerStr = template.formatFooter(payload)
    canvas.drawText(footerStr, contentLeft, innerRect.bottom - 42f, footerPaint)
    return bitmap
}

private fun renderMinimalistExcerptCard(
    payload: ExcerptSharePayload,
    template: ExcerptShareTemplate,
    palette: ExcerptCardPalette,
    font: ExcerptCardFont,
): Bitmap {
    val margin = 72f
    val padX = 82f
    val innerWidth = (CARD_WIDTH - margin * 2 - padX * 2).toInt()
    val quotePaint = createTextPaint(palette.primaryText, 41f, font)
    val notePaint = createTextPaint(palette.secondaryText, 30f, font)

    val normalizedQuote = payload.quote.trim().ifBlank { "无摘录内容" }
    val quoteLayout = buildStaticLayout(normalizedQuote, quotePaint, innerWidth, spacingMult = 1.56f)
    val noteText = payload.note.trim()
    val noteLayout = if (noteText.isNotEmpty()) {
        buildStaticLayout(noteText, notePaint, innerWidth - 40, spacingMult = 1.42f)
    } else null

    val totalHeight = (margin * 2 + 250f + quoteLayout.height + (noteLayout?.let { it.height + 70f } ?: 0f) + 180f)
        .roundToInt()
        .coerceAtLeast(1040)

    val bitmap = Bitmap.createBitmap(CARD_WIDTH, totalHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(palette.outerBg)

    val cardRect = RectF(margin, margin, CARD_WIDTH - margin, totalHeight - margin)
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.cardBg }
    canvas.drawRoundRect(cardRect, 34f, 34f, cardPaint)
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
        color = withAlpha(palette.borderColor, 0.22f)
    }
    canvas.drawRoundRect(cardRect, 34f, 34f, borderPaint)

    val contentLeft = cardRect.left + padX
    val markPaint = createTextPaint(withAlpha(palette.accentColor, 0.26f), 120f, ExcerptCardFont.SERIF, bold = true)
    canvas.drawText("“", contentLeft - 12f, cardRect.top + 148f, markPaint)

    val tagPaint = createTextPaint(palette.accentColor, 24f, ExcerptCardFont.MONOSPACE, bold = true)
    canvas.drawText(formatPlaceholders(template.headerText, payload), contentLeft + 80f, cardRect.top + 112f, tagPaint)

    val quoteTop = cardRect.top + 196f
    quoteLayout.drawAt(canvas, contentLeft, quoteTop)

    var cursorY = quoteTop + quoteLayout.height + 44f
    if (noteLayout != null) {
        val noteRect = RectF(contentLeft, cursorY, cardRect.right - padX, cursorY + noteLayout.height + 36f)
        cardPaint.color = palette.innerBoxBg
        canvas.drawRoundRect(noteRect, 18f, 18f, cardPaint)
        noteLayout.drawAt(canvas, noteRect.left + 20f, noteRect.top + 18f)
    }

    val footerY = cardRect.bottom - 94f
    val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = withAlpha(palette.borderColor, 0.16f)
        strokeWidth = 2f
    }
    canvas.drawLine(contentLeft, footerY - 38f, cardRect.right - padX, footerY - 38f, linePaint)
    val footerTitlePaint = createTextPaint(palette.primaryText, 29f, font, bold = true)
    val footerSubPaint = createTextPaint(palette.secondaryText, 24f, font)
    canvas.drawText(template.formatFooter(payload), contentLeft, footerY, footerTitlePaint)
    val chapterMeta = "${formatPlaceholders(template.badgeText, payload)} · ${payload.formattedDate}"
    canvas.drawText(chapterMeta, contentLeft, footerY + 38f, footerSubPaint)
    return bitmap
}

private fun renderMoonPhaseCard(
    payload: ExcerptSharePayload,
    template: ExcerptShareTemplate,
    palette: ExcerptCardPalette,
    font: ExcerptCardFont,
): Bitmap {
    val margin = 70f
    val padX = 86f
    val innerWidth = (CARD_WIDTH - margin * 2 - padX * 2).toInt()
    val quotePaint = createTextPaint(palette.primaryText, 39f, font)
    val notePaint = createTextPaint(palette.secondaryText, 29f, font)

    val normalizedQuote = payload.quote.trim().ifBlank { "无摘录内容" }
    val quoteLayout = buildStaticLayout(normalizedQuote, quotePaint, innerWidth, spacingMult = 1.56f)
    val noteText = payload.note.trim()
    val noteLayout = if (noteText.isNotEmpty()) {
        buildStaticLayout("注：$noteText", notePaint, innerWidth, spacingMult = 1.4f)
    } else null

    val totalHeight = (margin * 2 + 270f + quoteLayout.height + (noteLayout?.let { it.height + 56f } ?: 0f) + 180f)
        .roundToInt()
        .coerceAtLeast(1100)

    val bitmap = Bitmap.createBitmap(CARD_WIDTH, totalHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(palette.outerBg)

    val cardRect = RectF(margin, margin, CARD_WIDTH - margin, totalHeight - margin)
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.cardBg }
    canvas.drawRoundRect(cardRect, 28f, 28f, bgPaint)

    val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
        color = withAlpha(palette.borderColor, 0.35f)
    }
    canvas.drawRoundRect(
        RectF(cardRect.left + 20f, cardRect.top + 20f, cardRect.right - 20f, cardRect.bottom - 20f),
        20f,
        20f,
        framePaint,
    )

    // 5 lunar phase circles at top center
    val centerY = cardRect.top + 96f
    val centerX = cardRect.centerX()
    val moonFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accentColor }
    val moonCut = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.cardBg }
    val moonRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
        color = palette.accentColor
    }
    val offsets = listOf(-128f, -64f, 0f, 64f, 128f)
    offsets.forEachIndexed { idx, dx ->
        val cx = centerX + dx
        val r = if (idx == 2) 22f else 15f
        canvas.drawCircle(cx, centerY, r, moonFill)
        when (idx) {
            0 -> canvas.drawCircle(cx + 6f, centerY, r - 1f, moonCut)
            1 -> canvas.drawCircle(cx + 10f, centerY, r * 0.75f, moonCut)
            3 -> canvas.drawCircle(cx - 10f, centerY, r * 0.75f, moonCut)
            4 -> canvas.drawCircle(cx - 6f, centerY, r - 1f, moonCut)
        }
        canvas.drawCircle(cx, centerY, r, moonRing)
    }

    val headerPaint = createTextPaint(palette.secondaryText, 22f, ExcerptCardFont.MONOSPACE, bold = true)
    val header = formatPlaceholders(template.headerText, payload)
    canvas.drawText(header, centerX - headerPaint.measureText(header) / 2f, centerY + 52f, headerPaint)

    val contentLeft = cardRect.left + padX
    val quoteTop = cardRect.top + 206f
    quoteLayout.drawAt(canvas, contentLeft, quoteTop)

    var cursorY = quoteTop + quoteLayout.height + 42f
    if (noteLayout != null) {
        noteLayout.drawAt(canvas, contentLeft, cursorY)
    }

    val footerPaint = createTextPaint(palette.secondaryText, 26f, font)
    val badge = formatPlaceholders(template.badgeText, payload)
    val footer = template.formatFooter(payload)
    canvas.drawText(badge, contentLeft, cardRect.bottom - 94f, footerPaint)
    canvas.drawText(footer, contentLeft, cardRect.bottom - 54f, createTextPaint(palette.primaryText, 28f, font, bold = true))
    return bitmap
}

private fun renderWeReadCard(
    payload: ExcerptSharePayload,
    template: ExcerptShareTemplate,
    palette: ExcerptCardPalette,
    font: ExcerptCardFont,
): Bitmap {
    val margin = 64f
    val padX = 78f
    val innerWidth = (CARD_WIDTH - margin * 2 - padX * 2).toInt()
    val quotePaint = createTextPaint(palette.primaryText, 40f, font)
    val notePaint = createTextPaint(palette.secondaryText, 29f, font)

    val normalizedQuote = payload.quote.trim().ifBlank { "无摘录内容" }
    val quoteLayout = buildStaticLayout(normalizedQuote, quotePaint, innerWidth, spacingMult = 1.56f)
    val noteText = payload.note.trim()
    val noteLayout = if (noteText.isNotEmpty()) {
        buildStaticLayout("想法：$noteText", notePaint, innerWidth, spacingMult = 1.42f)
    } else null

    val totalHeight = (margin * 2 + 250f + quoteLayout.height + (noteLayout?.let { it.height + 70f } ?: 0f) + 190f)
        .roundToInt()
        .coerceAtLeast(1080)

    val bitmap = Bitmap.createBitmap(CARD_WIDTH, totalHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(palette.outerBg)

    val cardRect = RectF(margin, margin, CARD_WIDTH - margin, totalHeight - margin)
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.cardBg }
    canvas.drawRoundRect(cardRect, 28f, 28f, cardPaint)

    // Left accent strip & top header
    val contentLeft = cardRect.left + padX
    val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accentColor }
    canvas.drawRoundRect(
        RectF(cardRect.left + 44f, cardRect.top + 68f, cardRect.left + 54f, cardRect.top + 114f),
        5f,
        5f,
        accentPaint,
    )
    val titlePaint = createTextPaint(palette.primaryText, 28f, font, bold = true)
    canvas.drawText(formatPlaceholders(template.headerText, payload), cardRect.left + 74f, cardRect.top + 100f, titlePaint)

    val badgeStr = formatPlaceholders(template.badgeText, payload)
    val badgePaint = createTextPaint(palette.accentColor, 24f, ExcerptCardFont.MONOSPACE, bold = true)
    canvas.drawText(badgeStr, cardRect.right - padX - badgePaint.measureText(badgeStr), cardRect.top + 100f, badgePaint)

    val quoteTop = cardRect.top + 178f
    quoteLayout.drawAt(canvas, contentLeft, quoteTop)

    var cursorY = quoteTop + quoteLayout.height + 44f
    if (noteLayout != null) {
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(palette.borderColor, 0.16f)
            strokeWidth = 2f
        }
        canvas.drawLine(contentLeft, cursorY, cardRect.right - padX, cursorY, linePaint)
        cursorY += 28f
        noteLayout.drawAt(canvas, contentLeft, cursorY)
    }

    val footerBox = RectF(cardRect.left, cardRect.bottom - 144f, cardRect.right, cardRect.bottom)
    cardPaint.color = palette.innerBoxBg
    canvas.drawRoundRect(footerBox, 28f, 28f, cardPaint)
    val bookPaint = createTextPaint(palette.primaryText, 28f, font, bold = true)
    val subPaint = createTextPaint(palette.secondaryText, 24f, font)
    canvas.drawText(template.formatFooter(payload), contentLeft, footerBox.top + 62f, bookPaint)
    canvas.drawText(
        "AzukiReader · ${payload.formattedDate}",
        contentLeft,
        footerBox.top + 102f,
        subPaint,
    )
    return bitmap
}

fun saveExcerptBitmapToGallery(context: Context, bitmap: Bitmap): Result<Uri> = runCatching {
    val filename = "AzukiExcerpt_${System.currentTimeMillis()}.png"
    val resolver = context.contentResolver
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/AzukiReader")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("无法创建相册图片文件")
        resolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        } ?: error("无法写入相册图片流")
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        uri
    } else {
        @Suppress("DEPRECATION")
        val picturesDir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
            "AzukiReader",
        )
        picturesDir.mkdirs()
        val target = File(picturesDir, filename)
        FileOutputStream(target).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        FileProvider.getUriForFile(context, AppConst.authority, target)
    }
}

fun shareExcerptBitmap(context: Context, bitmap: Bitmap, quoteFallback: String): Result<Unit> = runCatching {
    val dir = File(context.cacheDir, "share_cards").apply { mkdirs() }
    val outFile = File(dir, "excerpt_${System.currentTimeMillis()}.png")
    FileOutputStream(outFile).use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
    val uri = FileProvider.getUriForFile(context, AppConst.authority, outFile)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, quoteFallback)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "分享书摘卡片"))
}
