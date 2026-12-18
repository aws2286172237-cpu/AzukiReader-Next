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

    // ── Persona 3 Reload 1:1 沉浸深海钴蓝 × 电光青 × 纯白反差（对齐视频 2 & 3） ─
    val p3rNavy   = Color(0xFF041442)            // 深海夜蓝（深底/硬投影/反白字色）
    val p3rCobalt = Color(0xFF004BE8)            // P3R 经典钴蓝（核心主舞台）
    val p3rAzure  = Color(0xFF008BFF)            // 水面辉光亮蓝
    val p3rCyan   = Color(0xFF2CE8FF)            // P3R 电光青（发光描边/图标/次高亮）
    val p3rIce    = Color(0xFFD9F6FF)            // 水波折射冰青（副文案/高光）

    // ── 兼容语义色别名 ─────────────────────────────────────────────────────
    val ink         = p3rNavy
    val paper       = Color(0xFF041C68)          // 深海钴蓝舞台底（彻底告别白纸换皮感）
    val scarlet     = Color(0xFFE60026)          // P3R 激活斜切刃与 < > 指示箭头
    val scarletDeep = Color(0xFFB5001E)
    val cyan        = p3rCyan
    val lime        = p3rCyan

    // ── 形状：利落斜切角 ──────────────────────────────────────────────────
    val cover = CutCornerShape(topEnd = 14.dp, bottomStart = 6.dp)
    val badge = CutCornerShape(5.dp)
    val shapes = Shapes(
        extraSmall = CutCornerShape(3.dp),
        small      = CutCornerShape(topEnd = 8.dp, bottomStart = 4.dp),
        medium     = cover,
        large      = CutCornerShape(topEnd = 22.dp, bottomStart = 11.dp),
        extraLarge = CutCornerShape(topStart = 14.dp, topEnd = 28.dp)
    )

    // ── 字体权重 ──────────────────────────────────────────────────────────
    fun typography(base: Typography) = base.copy(
        headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Black, letterSpacing = (-1.0).sp),
        titleLarge    = base.titleLarge.copy(fontWeight   = FontWeight.Black),
        titleMedium   = base.titleMedium.copy(fontWeight  = FontWeight.ExtraBold),
        labelLarge    = base.labelLarge.copy(fontWeight   = FontWeight.Bold, letterSpacing = 0.6.sp)
    )

    // ── 日间 / 沉浸方案：直接进入 P3R 亮钴蓝海洋舞台（纯白主字 + 电光青高亮） ───
    override val lightScheme = lightColorScheme(
        primary              = p3rCyan,           onPrimary              = p3rNavy,
        primaryContainer     = Color.White,       onPrimaryContainer     = p3rNavy,
        secondary            = p3rCobalt,         onSecondary            = Color.White,
        secondaryContainer   = Color(0xFF0B2F99), onSecondaryContainer   = Color.White,
        tertiary             = scarlet,           onTertiary             = Color.White,
        tertiaryContainer    = Color(0xFF0A2470), onTertiaryContainer    = p3rCyan,
        background           = Color(0xFF0038C2), onBackground           = Color.White,
        surface              = Color(0xFF061D66), onSurface              = Color.White,
        surfaceVariant       = Color(0xFF0B2A88), onSurfaceVariant       = p3rIce,
        surfaceContainerLowest  = Color(0xFF041342),
        surfaceContainerLow     = Color(0xFF072375),
        surfaceContainer        = Color(0xFF0A2C91),
        surfaceContainerHigh    = Color(0xFF0E37AD),
        surfaceContainerHighest = Color(0xFF1445C9),
        outline                 = p3rCyan.copy(alpha = 0.78f),
        outlineVariant          = p3rCyan.copy(alpha = 0.36f),
        inverseSurface          = Color.White,    inverseOnSurface        = p3rNavy,
        inversePrimary          = p3rCobalt,
        surfaceTint             = Color.Transparent
    )

    // ── 夜间 / 影时间方案：更深邃的午夜海蓝 + 霓虹电光青 ─────────────────────
    override val darkScheme = darkColorScheme(
        primary              = p3rCyan,           onPrimary              = p3rNavy,
        primaryContainer     = Color.White,       onPrimaryContainer     = p3rNavy,
        secondary            = p3rAzure,          onSecondary            = Color.White,
        secondaryContainer   = Color(0xFF09236E), onSecondaryContainer   = p3rIce,
        tertiary             = scarlet,           onTertiary             = Color.White,
        tertiaryContainer    = Color(0xFF081B54), onTertiaryContainer    = p3rCyan,
        background           = Color(0xFF020D2E), onBackground           = Color.White,
        surface              = Color(0xFF041340), onSurface              = Color.White,
        surfaceVariant       = Color(0xFF082061), onSurfaceVariant       = p3rIce,
        surfaceContainerLowest  = Color(0xFF02091F),
        surfaceContainerLow     = Color(0xFF05184F),
        surfaceContainer        = Color(0xFF08216B),
        surfaceContainerHigh    = Color(0xFF0C2B85),
        surfaceContainerHighest = Color(0xFF1136A1),
        outline                 = p3rCyan.copy(alpha = 0.75f),
        outlineVariant          = p3rCyan.copy(alpha = 0.30f),
        inverseSurface          = Color.White,    inverseOnSurface        = p3rNavy,
        inversePrimary          = p3rCobalt,
        surfaceTint             = Color.Transparent
    )
}
