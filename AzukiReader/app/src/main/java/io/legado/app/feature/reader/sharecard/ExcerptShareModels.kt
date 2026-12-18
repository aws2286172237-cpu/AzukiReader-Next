package io.legado.app.feature.reader.sharecard

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import splitties.init.appCtx
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Payload passed to the excerpt/bookmark/note template share sheet.
 */
data class ExcerptSharePayload(
    val quote: String,
    val note: String = "",
    val bookName: String = "",
    val author: String = "",
    val chapterTitle: String = "",
    val chapterIndex: Int = 0,
    val totalChapters: Int = 0,
    val timestampMillis: Long = System.currentTimeMillis(),
) {
    val progressPercent: Float
        get() = if (totalChapters > 0) {
            (((chapterIndex + 1).toFloat() / totalChapters.toFloat()) * 100f).coerceIn(1f, 100f)
        } else {
            35.4f
        }

    val formattedDate: String
        get() = SimpleDateFormat("yyyy.MM.dd", Locale.getDefault()).format(Date(timestampMillis))
}

enum class ExcerptCardPalette(
    val id: String,
    val label: String,
    val outerBg: Int,
    val shellBg: Int,
    val cardBg: Int,
    val innerBoxBg: Int,
    val primaryText: Int,
    val secondaryText: Int,
    val accentColor: Int,
    val secondaryAccent: Int,
    val borderColor: Int,
) {
    CLASSIC(
        id = "classic",
        label = "经典",
        outerBg = Color.parseColor("#ECEBE6"),
        shellBg = Color.parseColor("#D6D2C6"),
        cardBg = Color.parseColor("#DBE2C6"),
        innerBoxBg = Color.parseColor("#E6ECD4"),
        primaryText = Color.parseColor("#242922"),
        secondaryText = Color.parseColor("#575E4F"),
        accentColor = Color.parseColor("#6D1B2A"),
        secondaryAccent = Color.parseColor("#4A5A43"),
        borderColor = Color.parseColor("#353932"),
    ),
    TEAL(
        id = "teal",
        label = "青绿",
        outerBg = Color.parseColor("#E6F0EC"),
        shellBg = Color.parseColor("#B9D3C9"),
        cardBg = Color.parseColor("#EBF5F1"),
        innerBoxBg = Color.parseColor("#D9ECE5"),
        primaryText = Color.parseColor("#18332B"),
        secondaryText = Color.parseColor("#4B6D62"),
        accentColor = Color.parseColor("#1F7A63"),
        secondaryAccent = Color.parseColor("#2E8E75"),
        borderColor = Color.parseColor("#274C41"),
    ),
    BLUSH(
        id = "blush",
        label = "淡粉",
        outerBg = Color.parseColor("#F9EEF0"),
        shellBg = Color.parseColor("#ECCED4"),
        cardBg = Color.parseColor("#FFF6F7"),
        innerBoxBg = Color.parseColor("#FBE7EB"),
        primaryText = Color.parseColor("#3E2429"),
        secondaryText = Color.parseColor("#7D5860"),
        accentColor = Color.parseColor("#B84D67"),
        secondaryAccent = Color.parseColor("#D67D92"),
        borderColor = Color.parseColor("#6B424A"),
    ),
    COFFEE(
        id = "coffee",
        label = "咖啡",
        outerBg = Color.parseColor("#EFE6DC"),
        shellBg = Color.parseColor("#C7B29B"),
        cardBg = Color.parseColor("#F8F1E7"),
        innerBoxBg = Color.parseColor("#EDE0D1"),
        primaryText = Color.parseColor("#362519"),
        secondaryText = Color.parseColor("#6F5643"),
        accentColor = Color.parseColor("#7C4928"),
        secondaryAccent = Color.parseColor("#A56E49"),
        borderColor = Color.parseColor("#4D3525"),
    ),
    NAVY(
        id = "navy",
        label = "深蓝",
        outerBg = Color.parseColor("#101927"),
        shellBg = Color.parseColor("#1E2C42"),
        cardBg = Color.parseColor("#192538"),
        innerBoxBg = Color.parseColor("#24334C"),
        primaryText = Color.parseColor("#ECF2FC"),
        secondaryText = Color.parseColor("#9EB1CE"),
        accentColor = Color.parseColor("#6FA8FF"),
        secondaryAccent = Color.parseColor("#4C7FD4"),
        borderColor = Color.parseColor("#3B5174"),
    ),
    PAPER_WHITE(
        id = "paper_white",
        label = "纸白",
        outerBg = Color.parseColor("#F5F5F2"),
        shellBg = Color.parseColor("#E6E4DD"),
        cardBg = Color.parseColor("#FFFFFF"),
        innerBoxBg = Color.parseColor("#F5F4EE"),
        primaryText = Color.parseColor("#202124"),
        secondaryText = Color.parseColor("#66686C"),
        accentColor = Color.parseColor("#7D6B5D"),
        secondaryAccent = Color.parseColor("#9C8879"),
        borderColor = Color.parseColor("#34363A"),
    );

    companion object {
        fun fromId(id: String?): ExcerptCardPalette =
            entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}

enum class ExcerptCardFont(
    val id: String,
    val label: String,
) {
    SYSTEM("system", "系统字体"),
    SERIF("serif", "衬线字体"),
    ROUNDED("rounded", "圆体"),
    MONOSPACE("monospace", "等宽字体");

    fun resolveTypeface(bold: Boolean = false): Typeface {
        val base = when (this) {
            SYSTEM -> Typeface.DEFAULT
            SERIF -> Typeface.SERIF
            ROUNDED -> Typeface.create("sans-serif-rounded", Typeface.NORMAL)
                .takeIf { it != Typeface.DEFAULT } ?: Typeface.SANS_SERIF
            MONOSPACE -> Typeface.MONOSPACE
        }
        return if (bold) Typeface.create(base, Typeface.BOLD) else base
    }

    companion object {
        fun fromId(id: String?): ExcerptCardFont =
            entries.firstOrNull { it.id == id } ?: SERIF
    }
}

enum class ExcerptTemplateLayout(
    val id: String,
    val label: String,
) {
    HANDHELD_ACHIEVEMENT("handheld", "掌机成就"),
    POSTAGE_STAMP("stamp", "邮票明信片"),
    EXCERPT_CARD("excerpt", "极简摘抄卡"),
    MOON_PHASE("moon", "月相笔记"),
    WEREAD_STYLE("weread", "经典书摘卡");

    companion object {
        fun fromId(id: String?): ExcerptTemplateLayout =
            entries.firstOrNull { it.id == id } ?: HANDHELD_ACHIEVEMENT
    }
}

data class ExcerptShareTemplate(
    val id: String,
    val name: String,
    val layout: ExcerptTemplateLayout,
    val headerText: String,
    val badgeText: String,
    val footerPattern: String,
    val isBuiltIn: Boolean = false,
) {
    fun formatFooter(payload: ExcerptSharePayload): String {
        val book = payload.bookName.ifBlank { "未知书名" }
        val author = payload.author.ifBlank { "佚名" }
        val chapter = payload.chapterTitle.ifBlank { "第 ${payload.chapterIndex + 1} 章" }
        val progress = String.format(Locale.US, "%.1f%%", payload.progressPercent)
        return footerPattern
            .replace("{book}", book)
            .replace("{author}", author)
            .replace("{chapter}", chapter)
            .replace("{date}", payload.formattedDate)
            .replace("{progress}", progress)
    }
}

object ExcerptShareTemplateStore {
    private const val PREFS_NAME = "azuki_excerpt_share_templates"
    private const val KEY_CUSTOM_TEMPLATES = "custom_templates_json"
    private const val KEY_LAST_TEMPLATE_ID = "last_template_id"
    private const val KEY_LAST_PALETTE_ID = "last_palette_id"
    private const val KEY_LAST_FONT_ID = "last_font_id"

    val builtInTemplates: List<ExcerptShareTemplate> = listOf(
        ExcerptShareTemplate(
            id = "builtin_handheld",
            name = "掌机成就",
            layout = ExcerptTemplateLayout.HANDHELD_ACHIEVEMENT,
            headerText = "READ-BOY POCKET",
            badgeText = "阅读行者 · CHAPTER LOG",
            footerPattern = "/ {book} · {author}",
            isBuiltIn = true,
        ),
        ExcerptShareTemplate(
            id = "builtin_stamp",
            name = "邮票摘录模板",
            layout = ExcerptTemplateLayout.POSTAGE_STAMP,
            headerText = "EXCERPT POST",
            badgeText = "AIR MAIL · BOOKMARK",
            footerPattern = "《{book}》 · {author}",
            isBuiltIn = true,
        ),
        ExcerptShareTemplate(
            id = "builtin_excerpt",
            name = "imrfl-摘抄卡",
            layout = ExcerptTemplateLayout.EXCERPT_CARD,
            headerText = "READING NOTES",
            badgeText = "{chapter}",
            footerPattern = "{book} / {author}",
            isBuiltIn = true,
        ),
        ExcerptShareTemplate(
            id = "builtin_moon",
            name = "泮丨月相笔记",
            layout = ExcerptTemplateLayout.MOON_PHASE,
            headerText = "LUNAR MARGINALIA",
            badgeText = "月相阅读手记",
            footerPattern = "《{book}》 · {date}",
            isBuiltIn = true,
        ),
        ExcerptShareTemplate(
            id = "builtin_weread",
            name = "imrfl-仿微读卡片",
            layout = ExcerptTemplateLayout.WEREAD_STYLE,
            headerText = "每日书摘",
            badgeText = "{progress}",
            footerPattern = "—— {author} 《{book}》",
            isBuiltIn = true,
        ),
    )

    private val prefs by lazy {
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val _customTemplates = MutableStateFlow(loadCustomTemplates())
    val customTemplates: StateFlow<List<ExcerptShareTemplate>> = _customTemplates.asStateFlow()

    fun allTemplates(): List<ExcerptShareTemplate> = builtInTemplates + _customTemplates.value

    fun getLastTemplateId(): String =
        prefs.getString(KEY_LAST_TEMPLATE_ID, builtInTemplates.first().id)
            ?: builtInTemplates.first().id

    fun getLastPalette(): ExcerptCardPalette =
        ExcerptCardPalette.fromId(prefs.getString(KEY_LAST_PALETTE_ID, ExcerptCardPalette.CLASSIC.id))

    fun getLastFont(): ExcerptCardFont =
        ExcerptCardFont.fromId(prefs.getString(KEY_LAST_FONT_ID, ExcerptCardFont.SERIF.id))

    fun savePreferences(templateId: String, palette: ExcerptCardPalette, font: ExcerptCardFont) {
        prefs.edit()
            .putString(KEY_LAST_TEMPLATE_ID, templateId)
            .putString(KEY_LAST_PALETTE_ID, palette.id)
            .putString(KEY_LAST_FONT_ID, font.id)
            .apply()
    }

    fun upsertCustomTemplate(template: ExcerptShareTemplate): ExcerptShareTemplate {
        val sanitized = template.copy(
            id = template.id.ifBlank { "custom_${UUID.randomUUID().toString().take(8)}" },
            name = template.name.trim().ifBlank { "自定义模板" },
            headerText = template.headerText.trim().ifBlank { "MY EXCERPT" },
            badgeText = template.badgeText.trim().ifBlank { "{chapter}" },
            footerPattern = template.footerPattern.trim().ifBlank { "《{book}》 · {author}" },
            isBuiltIn = false,
        )
        val current = _customTemplates.value.toMutableList()
        val index = current.indexOfFirst { it.id == sanitized.id }
        if (index >= 0) {
            current[index] = sanitized
        } else {
            current.add(sanitized)
        }
        persistCustomTemplates(current)
        _customTemplates.value = current
        return sanitized
    }

    fun deleteCustomTemplate(id: String) {
        val current = _customTemplates.value.filterNot { it.id == id }
        persistCustomTemplates(current)
        _customTemplates.value = current
    }

    private fun loadCustomTemplates(): List<ExcerptShareTemplate> {
        val raw = prefs.getString(KEY_CUSTOM_TEMPLATES, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    add(
                        ExcerptShareTemplate(
                            id = obj.optString("id"),
                            name = obj.optString("name", "自定义模板"),
                            layout = ExcerptTemplateLayout.fromId(obj.optString("layout")),
                            headerText = obj.optString("headerText", "MY EXCERPT"),
                            badgeText = obj.optString("badgeText", "{chapter}"),
                            footerPattern = obj.optString("footerPattern", "《{book}》 · {author}"),
                            isBuiltIn = false,
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persistCustomTemplates(list: List<ExcerptShareTemplate>) {
        val array = JSONArray()
        list.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("layout", item.layout.id)
                    put("headerText", item.headerText)
                    put("badgeText", item.badgeText)
                    put("footerPattern", item.footerPattern)
                }
            )
        }
        prefs.edit().putString(KEY_CUSTOM_TEMPLATES, array.toString()).apply()
    }
}
