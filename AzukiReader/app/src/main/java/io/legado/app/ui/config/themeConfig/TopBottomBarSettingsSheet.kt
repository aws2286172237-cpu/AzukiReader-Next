package io.legado.app.ui.config.themeConfig

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.domain.model.settings.AppShellSettings
import io.legado.app.domain.model.settings.ThemeSettings
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.coui.appVerticalScroll
import io.legado.app.ui.widget.components.modalBottomSheet.AppModalBottomSheet
import io.legado.app.ui.widget.components.settingItem.CompactDropdownSettingItem
import io.legado.app.ui.widget.components.settingItem.CompactSwitchSettingItem
import io.legado.app.ui.widget.components.settingItem.SliderSettingItem

@Composable
fun TopBottomBarSettingsSheet(
    show: Boolean,
    appShell: AppShellSettings,
    theme: ThemeSettings,
    isMiuixEngine: Boolean,
    onDismissRequest: () -> Unit,
    onIntent: (ThemeConfigIntent) -> Unit,
) {
    fun updateTheme(transform: (ThemeSettings) -> ThemeSettings) =
        onIntent(ThemeConfigIntent.UpdateTheme(transform))

    AppModalBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        title = stringResource(R.string.top_bottom_bar_settings),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .appVerticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            val engine = LegadoTheme.composeEngine
            val isCoui = engine == ComposeEngine.Coui
            val nativeEffectsSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

            if (!isMiuixEngine && theme.appTheme != "wenku8") {
                CompactSwitchSettingItem(
                    title = stringResource(R.string.use_flexible_top_bar),
                    checked = theme.useFlexibleTopAppBar,
                    onCheckedChange = { checked ->
                        updateTheme { current -> current.copy(useFlexibleTopAppBar = checked) }
                    },
                )
            }

            if (engine == ComposeEngine.Material) {
                CompactDropdownSettingItem(
                    title = stringResource(R.string.top_bar_button_style),
                    selectedValue = theme.topBarButtonStyle,
                    displayEntries = stringArrayResource(R.array.top_bar_button_style),
                    entryValues = stringArrayResource(R.array.top_bar_button_style_value),
                    onValueChange = { value -> updateTheme { it.copy(topBarButtonStyle = value) } },
                )
                AnimatedVisibility(visible = theme.topBarButtonStyle != "plain") {
                    CompactSwitchSettingItem(
                        title = stringResource(R.string.merge_top_bar_actions),
                        checked = theme.mergeTopBarActions,
                        onCheckedChange = { checked ->
                            updateTheme { current -> current.copy(mergeTopBarActions = checked) }
                        },
                    )
                }
            } else if (engine == ComposeEngine.Mochi && !theme.flatUiEnabled) {
                CompactSwitchSettingItem(
                    title = stringResource(R.string.top_bar_button_liquid_glass),
                    description = stringResource(R.string.top_bar_button_liquid_glass_summary),
                    checked = theme.mochiTopBarLiquidGlass,
                    enabled = nativeEffectsSupported,
                    onCheckedChange = { checked ->
                        updateTheme { it.copy(mochiTopBarLiquidGlass = checked) }
                    },
                )
            }

            CompactSwitchSettingItem(
                title = stringResource(R.string.show_bottom_nav),
                description = stringResource(R.string.be_swiped),
                checked = appShell.showBottomView,
                onCheckedChange = { onIntent(ThemeConfigIntent.SetShowBottomView(it)) },
            )

            // 扁平化或全局透明玻璃开启时，由统一材质引擎接管透明度；关闭时展示独立不透明度调节避免冲突
            if (!theme.flatUiEnabled && !theme.globalGlassBlurEnabled && !isMiuixEngine) {
                SliderSettingItem(
                    title = stringResource(R.string.top_bar_opacity),
                    description = stringResource(
                        R.string.top_bar_opacity_summary,
                        theme.topBarOpacity,
                    ),
                    value = theme.topBarOpacity.toFloat(),
                    defaultValue = 100f,
                    valueRange = 0f..100f,
                    onValueChange = { value ->
                        updateTheme { current -> current.copy(topBarOpacity = value.toInt()) }
                    },
                )
                if (!isCoui) {
                    SliderSettingItem(
                        title = stringResource(R.string.bottom_bar_opacity),
                        description = stringResource(
                            R.string.bottom_bar_opacity_summary,
                            theme.bottomBarOpacity,
                        ),
                        value = theme.bottomBarOpacity.toFloat(),
                        defaultValue = 100f,
                        valueRange = 0f..100f,
                        onValueChange = { value ->
                            updateTheme { current -> current.copy(bottomBarOpacity = value.toInt()) }
                        },
                    )
                }
            }
        }
    }
}
