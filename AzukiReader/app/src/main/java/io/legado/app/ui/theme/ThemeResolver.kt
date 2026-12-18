package io.legado.app.ui.theme

import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import com.materialkolor.Contrast
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.ThemeColorSpec as MiuixThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle as MiuixPaletteStyle

object ThemeResolver {

    private const val COMPOSE_ENGINE_MIUIX = "miuix"
    internal const val COMPOSE_ENGINE_COUI = "coui"

    /**
     * 「主题风格」下拉里的档案模式虚拟值。
     *
     * 它不是一个真实的 composeEngine：档案风格由 `appTheme == "wenku8"` 表达。
     * 下拉把它和 Material / Miuix / Mochi / COUI 并列，选中时联动切配色，
     * 这样用户在一个控件里就能完整切换「整机观感」。
     */
    internal const val COMPOSE_ENGINE_WENKU8 = "wenku8"
    internal const val COMPOSE_ENGINE_SIGNAL = "signal_p5_zzz"
    internal const val COMPOSE_ENGINE_EINK = "eink"

    /** 档案风格的配色值，与 [AppThemeMode.Wenku8] 在 [appThemeModes] 里对应。 */
    internal const val APP_THEME_WENKU8 = "wenku8"
    /** 墨水瓶（E-Ink 高对比纸墨）主题色标识，与 [AppThemeMode.Elink] 对应。 */
    internal const val APP_THEME_EINK = "4"

    /** 离开档案风格时回落的配色（动态取色），保证引擎一换立刻有完整配色。 */
    internal const val APP_THEME_DYNAMIC = "0"
    /** 纯净「白色」主题色标识。 */
    internal const val APP_THEME_PURE_WHITE = "14"
    private const val MATERIAL_VERSION_EXPRESSIVE = "material3Expressive"

    private val appThemeModes = mapOf(
        "wenku8" to AppThemeMode.Wenku8,
        COMPOSE_ENGINE_SIGNAL to AppThemeMode.Signal,
        "0" to AppThemeMode.Dynamic,
        "1" to AppThemeMode.GR,
        "2" to AppThemeMode.Lemon,
        "3" to AppThemeMode.WH,
        "4" to AppThemeMode.Elink,
        "5" to AppThemeMode.Sora,
        "6" to AppThemeMode.August,
        "7" to AppThemeMode.Carlotta,
        "8" to AppThemeMode.Koharu,
        "9" to AppThemeMode.Yuuka,
        "10" to AppThemeMode.Phoebe,
        "11" to AppThemeMode.Mujika,
        "12" to AppThemeMode.Custom,
        "13" to AppThemeMode.Transparent,
        "14" to AppThemeMode.PureWhite,
    )

    private val materialPaletteStyles = mapOf(
        "tonalSpot" to PaletteStyle.TonalSpot,
        "neutral" to PaletteStyle.Neutral,
        "vibrant" to PaletteStyle.Vibrant,
        "expressive" to PaletteStyle.Expressive,
        "rainbow" to PaletteStyle.Rainbow,
        "fruitSalad" to PaletteStyle.FruitSalad,
        "monochrome" to PaletteStyle.Monochrome,
        "fidelity" to PaletteStyle.Fidelity,
        "content" to PaletteStyle.Content,
    )

    private val miuixPaletteStyles = mapOf(
        "tonalSpot" to MiuixPaletteStyle.TonalSpot,
        "neutral" to MiuixPaletteStyle.Neutral,
        "vibrant" to MiuixPaletteStyle.Vibrant,
        "expressive" to MiuixPaletteStyle.Expressive,
        "rainbow" to MiuixPaletteStyle.Rainbow,
        "fruitSalad" to MiuixPaletteStyle.FruitSalad,
        "monochrome" to MiuixPaletteStyle.Monochrome,
        "fidelity" to MiuixPaletteStyle.Fidelity,
        "content" to MiuixPaletteStyle.Content,
    )

    private val supportedSpec2025PaletteStyles = setOf(
        "tonalSpot",
        "neutral",
        "vibrant",
        "expressive"
    )

    fun resolveThemeMode(value: String): AppThemeMode {
        return appThemeModes[value] ?: AppThemeMode.Dynamic
    }

    fun resolvePaletteStyle(value: String?): PaletteStyle {
        return materialPaletteStyles[value] ?: PaletteStyle.TonalSpot
    }

    fun resolveContrastLevel(value: String = "Default"): Double {
        return runCatching { Contrast.valueOf(value).value }
            .getOrDefault(Contrast.Default.value)
    }

    fun resolveColorSchemeMode(value: String): ColorSchemeMode {
        return when (value) {
            "1" -> ColorSchemeMode.Light
            "2" -> ColorSchemeMode.Dark
            else -> ColorSchemeMode.System
        }
    }

    fun resolveMiuixColorSchemeMode(
        value: String,
        useMonet: Boolean
    ): ColorSchemeMode {
        val baseMode = resolveColorSchemeMode(value)
        if (!useMonet) return baseMode

        return when (baseMode) {
            ColorSchemeMode.Light -> ColorSchemeMode.MonetLight
            ColorSchemeMode.Dark -> ColorSchemeMode.MonetDark
            else -> ColorSchemeMode.MonetSystem
        }
    }

    fun resolveComposeEngine(value: String): ComposeEngine {
        return when {
            value.equals(COMPOSE_ENGINE_MIUIX, ignoreCase = true) -> ComposeEngine.Miuix
            value.equals("mochi", ignoreCase = true) -> ComposeEngine.Mochi
            value.equals(COMPOSE_ENGINE_COUI, ignoreCase = true) && isCouiSupported() -> ComposeEngine.Coui
            else -> ComposeEngine.Material
        }
    }

    /**
     * 是否使用悬浮底栏。
     *
     * 扁平化打开时一律 false：COUI 的强制悬浮也要被覆盖，否则「纯色贴底」在 COUI 上失效。
     */
    internal fun useFloatingBottomBar(
        engine: ComposeEngine,
        preference: Boolean,
        flatUiEnabled: Boolean = false,
        isEInk: Boolean = false,
    ): Boolean = !flatUiEnabled && !isEInk && (engine == ComposeEngine.Coui || preference)

    @ChecksSdkIntAtLeast(api = Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    internal fun isCouiSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE

    fun resolveColorSpecVersion(colorSpec: ThemeColorSpec): ColorSpec.SpecVersion {
        return when (colorSpec) {
            ThemeColorSpec.SPEC_2025 -> ColorSpec.SpecVersion.SPEC_2025
            ThemeColorSpec.SPEC_2021 -> ColorSpec.SpecVersion.SPEC_2021
        }
    }

    fun resolveColorSpecFromMaterialVersion(value: String?): ThemeColorSpec {
        return if (value == MATERIAL_VERSION_EXPRESSIVE) {
            ThemeColorSpec.SPEC_2025
        } else {
            ThemeColorSpec.SPEC_2021
        }
    }

    fun resolveMiuixPaletteStyle(value: String?): MiuixPaletteStyle {
        return miuixPaletteStyles[value] ?: MiuixPaletteStyle.TonalSpot
    }

    fun resolveMiuixColorSpec(
        materialVersion: String?,
        paletteStyle: String?
    ): MiuixThemeColorSpec {
        val useSpec2025 = resolveColorSpecFromMaterialVersion(materialVersion) == ThemeColorSpec.SPEC_2025
        val supportsSpec2025 = paletteStyle in supportedSpec2025PaletteStyles

        return if (useSpec2025 && supportsSpec2025) {
            MiuixThemeColorSpec.Spec2025
        } else {
            MiuixThemeColorSpec.Spec2021
        }
    }
}
