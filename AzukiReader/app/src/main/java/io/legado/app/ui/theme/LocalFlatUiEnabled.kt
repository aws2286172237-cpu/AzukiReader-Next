package io.legado.app.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * 「扁平化界面」全局开关。
 *
 * 与「轻量效果」([io.legado.app.domain.model.settings.ThemeSettings.wenku8ReducedEffects])
 * 是两套独立的东西：
 * - 轻量效果管折射、纸片动画、立体书架这些**观感特效**；
 * - 扁平化管毛玻璃、阴影、悬浮底栏这些**结构装饰**，把整个 App 收成纯色贴底布局。
 *
 * 用 staticCompositionLocalOf：取值在 Activity 根部一次性提供，切换开关本来就会
 * 重组整棵树，不需要细粒度的读取跟踪。
 */
val LocalFlatUiEnabled = staticCompositionLocalOf { false }