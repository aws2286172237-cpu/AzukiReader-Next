package io.legado.app.ui.book.explore

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import splitties.init.appCtx

/**
 * 发现书籍页 6 种可切换排版视图。
 */
enum class ExploreLayoutStyle(
    val id: Int,
    val title: String,
    val shortTitle: String,
) {
    BENTO_WALL(
        id = 0,
        title = "拼接封面墙",
        shortTitle = "拼接墙",
    ),
    FOCUS_CAROUSEL(
        id = 1,
        title = "焦点叠层轮播",
        shortTitle = "叠层轮播",
    ),
    WATERFALL(
        id = 2,
        title = "番茄双列瀑布流",
        shortTitle = "瀑布流",
    ),
    CAPSULE_LIST(
        id = 3,
        title = "胶囊元数据列表",
        shortTitle = "胶囊列表",
    ),
    POSTER_GRID(
        id = 4,
        title = "三列纯净海报墙",
        shortTitle = "海报墙",
    ),
    PERSPECTIVE_FLOW(
        id = 5,
        title = "时光书海透视流",
        shortTitle = "时光书海",
    );

    companion object {
        fun fromId(id: Int): ExploreLayoutStyle =
            entries.firstOrNull { it.id == id } ?: CAPSULE_LIST
    }
}

/**
 * 独立轻量的发现页排版偏好存储，跨分类 Tab 与独立发现页实时同步并持久化。
 *
 * 读取与写入全部做安全兜底，且升级至 v2 存储键，避免旧版已写入的异常状态导致进入即闪退。
 */
object ExploreLayoutStore {
    private const val PREF_NAME = "explore_layout_prefs"
    private const val KEY_LAYOUT_STYLE = "explore_layout_style_v2"

    private val prefs by lazy {
        runCatching {
            appCtx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        }.getOrNull()
    }

    private val _style = MutableStateFlow(readInitialStyle())
    val style: StateFlow<ExploreLayoutStyle> = _style.asStateFlow()

    private fun readInitialStyle(): ExploreLayoutStyle {
        return runCatching {
            val savedId = prefs?.getInt(KEY_LAYOUT_STYLE, ExploreLayoutStyle.CAPSULE_LIST.id)
                ?: ExploreLayoutStyle.CAPSULE_LIST.id
            ExploreLayoutStyle.fromId(savedId)
        }.getOrDefault(ExploreLayoutStyle.CAPSULE_LIST)
    }

    fun setStyle(style: ExploreLayoutStyle) {
        if (_style.value == style) return
        _style.value = style
        runCatching {
            prefs?.edit()?.putInt(KEY_LAYOUT_STYLE, style.id)?.apply()
        }
    }
}
