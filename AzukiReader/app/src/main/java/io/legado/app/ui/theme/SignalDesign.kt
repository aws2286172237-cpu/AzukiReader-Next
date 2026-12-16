package io.legado.app.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal object SignalDesign : BaseColorScheme() {
    const val id = "signal_p5_zzz"
    val enabled: Boolean
        @androidx.compose.runtime.Composable get() = LocalAppUiConfiguration.current.appShell.composeEngine == id

    // ── 核心色板（对齐参考图 P5R×ZZZ 联动截图）──────────────────────────
    val ink     = Color(0xFF0D0D0F)              // 近黑，用于描边、文字、阴影
    val paper   = Color(0xFFF8F7F2)              // 暖白底色
    // 荧光黄绿：比旧版更饱和，贴近图中高亮值块/进度条颜色
    val lime    = Color(0xFFCCFF00)
    // 主红：P5R 标志红，图中按钮/选中高亮
    val scarlet = Color(0xFFE8003A)
    // 蓝青：绝区零联动点缀色，图中斜线装饰和标签偶发出现
    val cyan    = Color(0xFF00C8E8)

    // ── 旧版大写常量兼容别名 ─────────────────────────────────────────────
    // SignalThemeComponents.kt / SignalCharacterSelectHeader.kt 等既有文件仍按旧命名
    // 引用这些常量，保留别名可避免大范围改写；新代码请统一使用小写版本。
    @Deprecated("使用 ink", ReplaceWith("ink"))
    val Ink = ink
    @Deprecated("使用 paper", ReplaceWith("paper"))
    val Paper = paper
    @Deprecated("使用 lime", ReplaceWith("lime"))
    val Lime = lime
    @Deprecated("使用 scarlet", ReplaceWith("scarlet"))
    val Scarlet = scarlet
    @Deprecated("使用 cyan", ReplaceWith("cyan"))
    val Cyan = cyan
    val MutedInk = Color(0xFF41464E)

    // ── 形状 ─────────────────────────────────────────────────────────────
    // 参考图：卡片左上/右下等切，书架角标四角等切
    val cover = CutCornerShape(topEnd = 14.dp, bottomStart = 6.dp)
    val badge = CutCornerShape(6.dp)             // 数字角标（01/02 等）等切
    @Deprecated("使用 cover", ReplaceWith("cover"))
    val CardShape = cover
    val shapes = Shapes(
        extraSmall = CutCornerShape(3.dp),
        small      = CutCornerShape(topEnd = 7.dp, bottomStart = 4.dp),
        medium     = cover,
        large      = CutCornerShape(topEnd = 22.dp, bottomStart = 11.dp),
        extraLarge = CutCornerShape(topStart = 14.dp, topEnd = 28.dp)
    )

    // ── 字体权重 ──────────────────────────────────────────────────────────
    fun typography(base: Typography) = base.copy(
        headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Black,  letterSpacing = (-1.0).sp),
        titleLarge    = base.titleLarge.copy(fontWeight   = FontWeight.Black),
        titleMedium   = base.titleMedium.copy(fontWeight  = FontWeight.ExtraBold),
        labelLarge    = base.labelLarge.copy(fontWeight   = FontWeight.Bold, letterSpacing = 0.8.sp)
    )

    // ── 亮色方案 ──────────────────────────────────────────────────────────
    // 整体：白底、黑字、红色主色、黄绿次色；对齐参考图「设置」「书架」「发现」截图
    override val lightScheme = lightColorScheme(
        primary              = scarlet,          onPrimary              = Color.White,
        primaryContainer     = scarlet,          onPrimaryContainer     = Color.White,
        secondary            = ink,              onSecondary            = lime,
        secondaryContainer   = lime,             onSecondaryContainer   = ink,
        tertiary             = Color(0xFF005A8A), onTertiary            = Color.White,
        tertiaryContainer    = cyan,             onTertiaryContainer    = ink,
        background           = paper,            onBackground           = ink,
        surface              = paper,            onSurface              = ink,
        surfaceVariant       = Color(0xFFE8E7E0), onSurfaceVariant      = Color(0xFF404044),
        surfaceContainerLowest  = Color.White,
        surfaceContainerLow     = Color(0xFFF4F3EE),
        surfaceContainer        = Color(0xFFEEEDE7),
        surfaceContainerHigh    = Color(0xFFE6E5DF),
        surfaceContainerHighest = Color(0xFFDEDDD8),
        outline                 = Color(0xFF5A5A5E),
        outlineVariant          = Color(0xFFBBBBB6),
        inverseSurface          = ink,           inverseOnSurface        = paper,
        inversePrimary          = lime,
        surfaceTint             = Color.Transparent
    )

    // ── 暗色方案 ──────────────────────────────────────────────────────────
    override val darkScheme = darkColorScheme(
        primary              = lime,             onPrimary              = ink,
        primaryContainer     = scarlet,          onPrimaryContainer     = Color.White,
        secondary            = Color(0xFFFF7A8C), onSecondary           = ink,
        secondaryContainer   = lime,             onSecondaryContainer   = ink,
        tertiary             = paper,            onTertiary             = ink,
        tertiaryContainer    = Color(0xFF1C2830), onTertiaryContainer   = cyan,
        background           = ink,              onBackground           = paper,
        surface              = ink,              onSurface              = paper,
        surfaceVariant       = Color(0xFF2A2C32), onSurfaceVariant      = Color(0xFFC4C5C0),
        surfaceContainerLowest  = Color(0xFF07080A),
        surfaceContainerLow     = Color(0xFF141518),
        surfaceContainer        = Color(0xFF1C1D22),
        surfaceContainerHigh    = Color(0xFF262830),
        surfaceContainerHighest = Color(0xFF32343C),
        outline                 = Color(0xFF8A8C92),
        outlineVariant          = Color(0xFF42444A),
        inverseSurface          = paper,         inverseOnSurface        = ink,
        inversePrimary          = scarlet,
        surfaceTint             = Color.Transparent
    )
}
