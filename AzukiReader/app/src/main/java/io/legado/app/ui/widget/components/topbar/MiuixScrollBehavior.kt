package io.legado.app.ui.widget.components.topbar

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import top.yukonga.miuix.kmp.basic.ScrollBehavior


interface GlassTopAppBarScrollBehavior {
    // 滚动连接器
    val nestedScrollConnection: NestedScrollConnection

    // 折叠进度：0f 表示完全展开，1f 表示完全折叠。
    val collapsedFraction: Float

    // 内容向上滚入顶栏背后的平滑进度（0f 在顶部 -> 1f 滚入顶栏背后），驱动相册同款渐进模糊。
    val scrollProgress: Float
        get() = collapsedFraction.coerceIn(0f, 1f)
}

@OptIn(ExperimentalMaterial3Api::class)
class M3GlassScrollBehavior(
    val m3Behavior: TopAppBarScrollBehavior
) : GlassTopAppBarScrollBehavior {
    override val nestedScrollConnection: NestedScrollConnection
        get() = m3Behavior.nestedScrollConnection

    override val collapsedFraction: Float
        get() = m3Behavior.state.collapsedFraction

    override val scrollProgress: Float
        get() = maxOf(
            m3Behavior.state.collapsedFraction,
            (-m3Behavior.state.contentOffset / 160f).coerceIn(0f, 1f),
        ).coerceIn(0f, 1f)
}

class MiuixGlassScrollBehavior(
    val miuixBehavior: ScrollBehavior
) : GlassTopAppBarScrollBehavior {
    override val nestedScrollConnection: NestedScrollConnection
        get() = miuixBehavior.nestedScrollConnection

    override val collapsedFraction: Float
        get() = miuixBehavior.state.collapsedFraction

    override val scrollProgress: Float
        get() = maxOf(
            miuixBehavior.state.collapsedFraction,
            (-miuixBehavior.state.contentOffset / 160f).coerceIn(0f, 1f),
        ).coerceIn(0f, 1f)
}
