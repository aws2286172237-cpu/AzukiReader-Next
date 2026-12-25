package io.legado.app.ui.widget.components.menuItem

import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.currentCompositionLocalContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import com.itos.coui.menu.CouiMenuDefaults
import io.legado.app.domain.model.settings.hasBackgroundImage
import io.legado.app.ui.theme.ApplyPopupWindowGlassBlur
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.EinkDesign
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.SignalDesign
import io.legado.app.ui.theme.LocalAppBackgroundRendered
import io.legado.app.ui.theme.LocalAppUiConfiguration
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.theme.LocalHasMiuixPopupHost
import io.legado.app.ui.theme.LocalMiuixBarBackdrop
import io.legado.app.ui.theme.ProvideAppContentColor
import io.legado.app.ui.theme.ProvideAppDensity
import io.legado.app.ui.theme.isGlobalGlassBlurActive
import io.legado.app.ui.theme.rememberOpaqueColorScheme
import io.legado.app.ui.theme.resolveGlobalGlassBorder
import io.legado.app.ui.theme.resolveGlobalGlassSurfaceColor
import io.legado.app.ui.theme.resolveOverlayGlassBlurDp
import io.legado.app.ui.theme.resolveOverlayGlassSurfaceColor
import io.legado.app.ui.theme.resolveUserGlassAlpha
import io.legado.app.ui.theme.resolveUserGlassBlurDp
import io.legado.app.ui.theme.resolveVideoGlassBorderBrush
import io.legado.app.ui.widget.components.LocalAppGlassOverlay
import io.legado.app.ui.widget.components.mochi.AppMochiPopover
import io.legado.app.ui.widget.components.modalBottomSheet.LocalReaderSheetBackdropColor
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.glass.GlassDropdownPopup
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.GlassTransformPopup
import top.yukonga.miuix.kmp.window.WindowListPopup

internal val LocalUseWindowPopupForMochiMenu = staticCompositionLocalOf { false }

/** True while menu rows sit inside a glass panel, so they must not paint their own fill. */
internal val LocalGlassPopupContent = compositionLocalOf { false }

/**
 * Anchor for an OS4 glass menu: the popup anchor plus the anchor control's root bounds.
 * [bounds] is only used for placement; [anchor] carries the shared morph/progress state.
 */
@Stable
class GlassMenuAnchor(
    val anchor: GlassPopupAnchor,
    val bounds: Rect,
    val icon: (@Composable () -> Unit)? = null,
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RoundDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = defaultRoundDropdownShape(),
    shadowElevation: Dp = 4.dp,
    verticalSpacing: Dp = defaultRoundDropdownSpacing(),
    mochiAnchorMaxWidth: Dp = Dp.Unspecified,
    glassAnchor: GlassMenuAnchor? = null,
    content: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit
) {
    val engine = LegadoTheme.composeEngine
    val flatUi = LocalFlatUiEnabled.current
    val isEInk = LegadoTheme.isEInk
    val isDark = LegadoTheme.isDark
    val themeConfig = LocalAppUiConfiguration.current.theme
    val hasWallpaper = !isEInk && (themeConfig.hasBackgroundImage(isDark) || LocalAppBackgroundRendered.current)
    val globalGlassActive = !isEInk && !flatUi && isGlobalGlassBlurActive()
    val overlayBlurDp = resolveOverlayGlassBlurDp()
    val activity = LocalActivity.current
    val canHardwareWindowBlur = remember(activity) {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            runCatching { activity?.window?.windowManager?.isCrossWindowBlurEnabled == true }.getOrDefault(false)
    }
    val hasRealOverlayBlur = themeConfig.overlayBlurEnabled && canHardwareWindowBlur && overlayBlurDp > 0.5.dp
    // 开启自定义壁纸（含扁平化模式）或开启全局玻璃模糊时，下拉菜单统一与「布局设置」保持一致的毛玻璃与透明度，避免大白块。
    val wantUnifiedGlassMenu = !isEInk && !LegadoTheme.isSignal && (globalGlassActive || hasWallpaper)
    val readerSheetTint = LocalReaderSheetBackdropColor.current
    val popupContainerColor = when {
        isEInk -> EinkDesign.paper(isDark)
        !flatUi && readerSheetTint != null ->
            readerSheetTint.copy(alpha = if (isDark) 0.88f else 0.90f)
        globalGlassActive ->
            resolveOverlayGlassSurfaceColor(hasRealBackdropBlur = hasRealOverlayBlur, isDark = isDark)
        hasWallpaper && !flatUi ->
            resolveOverlayGlassSurfaceColor(hasRealBackdropBlur = hasRealOverlayBlur, isDark = isDark)
        else ->
            LegadoTheme.colorScheme.surfaceContainer
    }
    val glassOverlay = LocalAppGlassOverlay.current

    if (!isEInk && !flatUi && engine == ComposeEngine.Miuix && glassOverlay != null && LocalHasMiuixPopupHost.current &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        themeConfig.useHyperOs4Components
    ) {
        val key = remember { Any() }
        val backdrop = LocalMiuixBarBackdrop.current.takeIf { overlayBlurDp > 0.5.dp }
        val localContext = currentCompositionLocalContext
        var parentBounds by remember { mutableStateOf(Rect.Zero) }
        if (glassAnchor == null) {
            // Match WindowListPopup's anchor contract without adding layout space.
            Layout(
                content = {},
                modifier = Modifier.onGloballyPositioned {
                    parentBounds = it.parentLayoutCoordinates?.boundsInRoot() ?: Rect.Zero
                },
            ) { _, _ -> layout(0, 0) {} }
        }
        val anchorBounds = glassAnchor?.bounds ?: parentBounds
        val rows: @Composable ColumnScope.() -> Unit = {
            CompositionLocalProvider(LocalGlassPopupContent provides true) {
                content(onDismissRequest)
            }
        }
        val popupContent = remember(glassOverlay) { mutableStateOf<@Composable BoxScope.() -> Unit>({}) }
        SideEffect {
            popupContent.value = popup@{
                val origin = glassOverlay.origin ?: return@popup
                if (anchorBounds.isEmpty) return@popup
                CompositionLocalProvider(localContext) {
                    if (glassAnchor?.icon != null && origin == Offset.Zero) {
                        GlassTransformPopup(
                            show = expanded,
                            onDismissRequest = onDismissRequest,
                            anchor = glassAnchor.anchor,
                            anchorContent = glassAnchor.icon,
                            backdrop = backdrop,
                            modifier = modifier,
                            content = rows,
                        )
                    } else {
                        GlassDropdownPopup(
                            show = expanded,
                            onDismissRequest = onDismissRequest,
                            anchorBounds = anchorBounds.translate(-origin),
                            anchor = glassAnchor?.anchor,
                            backdrop = backdrop,
                            modifier = modifier,
                            content = rows,
                        )
                    }
                }
            }
        }
        DisposableEffect(glassOverlay, key) {
            glassOverlay.register(key) { popupContent.value(this) }
            onDispose { glassOverlay.remove(key) }
        }
        return
    }

    when {
        isEInk -> {
            val colorScheme = rememberOpaqueColorScheme()
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = onDismissRequest,
                modifier = modifier,
                shape = RoundedCornerShape(4.dp),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                border = BorderStroke(
                    if (flatUi) 0.75.dp else 1.25.dp,
                    if (flatUi) EinkDesign.hairline(isDark) else EinkDesign.border(isDark),
                ),
                containerColor = EinkDesign.paper(isDark),
            ) {
                ProvideAppDensity {
                    MaterialExpressiveTheme(
                        colorScheme = colorScheme,
                        typography = MaterialTheme.typography,
                        motionScheme = MotionScheme.expressive(),
                        shapes = MaterialTheme.shapes
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            content(onDismissRequest)
                        }
                    }
                }
            }
        }
        wantUnifiedGlassMenu -> {
            val colorScheme = rememberOpaqueColorScheme()
            val glassShape = RoundedCornerShape(18.dp)
            val cleanGlassBg = resolveOverlayGlassSurfaceColor(hasRealBackdropBlur = false, isDark = isDark)
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = onDismissRequest,
                modifier = modifier,
                shape = glassShape,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                border = BorderStroke(
                    0.75.dp,
                    if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
                ),
                containerColor = cleanGlassBg,
            ) {
                ProvideAppDensity {
                    MaterialExpressiveTheme(
                        colorScheme = colorScheme,
                        typography = MaterialTheme.typography,
                        motionScheme = if (LegadoTheme.isWenku8) io.legado.app.core.designsystem.wenku8.effects.Wenku8MotionScheme else MotionScheme.expressive(),
                        shapes = MaterialTheme.shapes
                    ) {
                        CompositionLocalProvider(LocalGlassPopupContent provides true) {
                            Column(
                                modifier = Modifier.widthIn(min = 196.dp),
                                verticalArrangement = Arrangement.spacedBy(verticalSpacing)
                            ) {
                                content(onDismissRequest)
                            }
                        }
                    }
                }
            }
        }
        engine == ComposeEngine.Miuix -> {
            val popupContentColor = LegadoTheme.colorScheme.onSurface
            WindowListPopup(
                show = expanded,
                onDismissRequest = onDismissRequest,
                popupModifier = modifier
            ) {
                ProvideAppDensity {
                    ProvideAppContentColor(popupContentColor) {
                        ListPopupColumn {
                            Column(modifier = Modifier.background(popupContainerColor)) {
                                Spacer(Modifier.height(12.dp))
                                content(onDismissRequest)
                                Spacer(Modifier.height(12.dp))
                            }
                        }
                    }
                }
            }
        }
        engine == ComposeEngine.Mochi && !LocalUseWindowPopupForMochiMenu.current -> AppMochiPopover(
            expanded, onDismissRequest, modifier, maxAnchorWidth = mochiAnchorMaxWidth,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(verticalSpacing)) {
                content(onDismissRequest)
            }
        }
        else -> {
            val isSignal = LegadoTheme.isSignal
            val colorScheme = rememberOpaqueColorScheme()
            val resolvedContainerColor = when {
                isSignal -> SignalDesign.p3rNavy
                flatUi -> LegadoTheme.colorScheme.surface
                engine == ComposeEngine.Coui -> CouiMenuDefaults.style().colors.container
                else -> LegadoTheme.colorScheme.surfaceContainerLow
            }
            val glassBorder = when {
                isSignal -> BorderStroke(1.5.dp, SignalDesign.p3rCyan.copy(alpha = 0.85f))
                else -> null
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = onDismissRequest,
                modifier = modifier,
                shape = if (isSignal) SignalDesign.cover else shape,
                tonalElevation = if (isSignal || flatUi) 0.dp else 3.dp,
                shadowElevation = if (flatUi) 0.dp else if (isSignal) 10.dp else shadowElevation,
                border = glassBorder,
                containerColor = resolvedContainerColor,
            ) {
                ProvideAppDensity {
                    MaterialExpressiveTheme(
                        colorScheme = colorScheme,
                        typography = MaterialTheme.typography,
                        motionScheme = if (LegadoTheme.isWenku8) io.legado.app.core.designsystem.wenku8.effects.Wenku8MotionScheme else MotionScheme.expressive(),
                        shapes = MaterialTheme.shapes
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(verticalSpacing)
                        ) {
                            content(onDismissRequest)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RoundDropdownMenuLazy(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = defaultRoundDropdownShape(),
    shadowElevation: Dp = 4.dp,
    verticalSpacing: Dp = defaultRoundDropdownSpacing(),
    maxHeight: Dp = Dp.Unspecified,
    menuWidth: Dp = 280.dp,
    content: LazyListScope.(dismiss: () -> Unit) -> Unit
) {
    // Resolve against the host window before entering Popup's separate composition.
    // Like the group menu, allow a long list to use the available height instead of a fixed cap.
    val density = LocalDensity.current
    val windowHeight = LocalWindowInfo.current.containerSize.height
    val safeInsets = WindowInsets.safeDrawing
    val viewportHeight = if (maxHeight.isSpecified) maxHeight else with(density) {
        (windowHeight - safeInsets.getTop(this) - safeInsets.getBottom(this))
            .coerceAtLeast(0).toDp().minus(48.dp).coerceAtLeast(48.dp)
    }
    val flatUi = LocalFlatUiEnabled.current
    val isEInk = LegadoTheme.isEInk
    val isDark = LegadoTheme.isDark
    val themeConfig = LocalAppUiConfiguration.current.theme
    val hasWallpaper = !isEInk && (themeConfig.hasBackgroundImage(isDark) || LocalAppBackgroundRendered.current)
    val globalGlassActive = !isEInk && !flatUi && isGlobalGlassBlurActive()
    val overlayBlurDp = resolveOverlayGlassBlurDp()
    val activity = LocalActivity.current
    val canHardwareWindowBlur = remember(activity) {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            runCatching { activity?.window?.windowManager?.isCrossWindowBlurEnabled == true }.getOrDefault(false)
    }
    val hasRealOverlayBlur = themeConfig.overlayBlurEnabled && canHardwareWindowBlur && overlayBlurDp > 0.5.dp
    // 开启自定义壁纸（含扁平化模式）或开启全局玻璃模糊时，下拉菜单统一与「布局设置」保持一致的毛玻璃与透明度，避免大白块。
    val wantUnifiedGlassMenu = !isEInk && !LegadoTheme.isSignal && (globalGlassActive || hasWallpaper)
    val popupContainerColor = if (isEInk) {
        EinkDesign.paper(isDark)
    } else if (wantUnifiedGlassMenu) {
        resolveOverlayGlassSurfaceColor(hasRealBackdropBlur = hasRealOverlayBlur, isDark = isDark)
    } else {
        LegadoTheme.colorScheme.surfaceContainer
    }

    if (isEInk) {
        val colorScheme = rememberOpaqueColorScheme()
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            shape = RoundedCornerShape(4.dp),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            border = BorderStroke(
                if (flatUi) 0.75.dp else 1.25.dp,
                if (flatUi) EinkDesign.hairline(isDark) else EinkDesign.border(isDark),
            ),
            containerColor = EinkDesign.paper(isDark),
        ) {
            ProvideAppDensity {
                MaterialExpressiveTheme(
                    colorScheme = colorScheme,
                    typography = MaterialTheme.typography,
                    motionScheme = MotionScheme.expressive(),
                    shapes = MaterialTheme.shapes
                ) {
                    LazyMenuViewport(menuWidth, viewportHeight) {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            content(onDismissRequest)
                        }
                    }
                }
            }
        }
        return
    }

    if (wantUnifiedGlassMenu) {
        val colorScheme = rememberOpaqueColorScheme()
        val cleanGlassBg = resolveOverlayGlassSurfaceColor(hasRealBackdropBlur = false, isDark = isDark)
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            shape = RoundedCornerShape(18.dp),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            border = BorderStroke(
                0.75.dp,
                if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
            ),
            containerColor = cleanGlassBg,
        ) {
            ProvideAppDensity {
                MaterialExpressiveTheme(
                    colorScheme = colorScheme,
                    typography = MaterialTheme.typography,
                    motionScheme = if (LegadoTheme.isWenku8) io.legado.app.core.designsystem.wenku8.effects.Wenku8MotionScheme else MotionScheme.expressive(),
                    shapes = MaterialTheme.shapes
                ) {
                    CompositionLocalProvider(LocalGlassPopupContent provides true) {
                        LazyMenuViewport(menuWidth, viewportHeight) {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(verticalSpacing)) {
                                content(onDismissRequest)
                            }
                        }
                    }
                }
            }
        }
        return
    }

    when (LegadoTheme.composeEngine) {
        ComposeEngine.Miuix -> {
            val popupContentColor = LegadoTheme.colorScheme.onSurface
            WindowListPopup(
                show = expanded,
                onDismissRequest = onDismissRequest,
                popupModifier = modifier
            ) {
                ProvideAppDensity {
                    ProvideAppContentColor(popupContentColor) {
                        ListPopupColumn {
                            LazyMenuViewport(menuWidth, viewportHeight) {
                                LazyColumn(
                                    modifier = Modifier.background(popupContainerColor),
                                    verticalArrangement = Arrangement.spacedBy(verticalSpacing)
                                ) {
                                    item { Spacer(Modifier.height(12.dp)) }
                                    content(onDismissRequest)
                                    item { Spacer(Modifier.height(12.dp)) }
                                }
                            }
                        }
                    }
                }
            }
        }
        ComposeEngine.Mochi -> AppMochiPopover(expanded, onDismissRequest, modifier, menuWidth) {
            LazyMenuViewport(menuWidth, viewportHeight) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(verticalSpacing)) {
                    content(onDismissRequest)
                }
            }
        }
        ComposeEngine.Material, ComposeEngine.Coui -> {
            val colorScheme = rememberOpaqueColorScheme()
            val resolvedContainerColor = when {
                flatUi -> LegadoTheme.colorScheme.surface
                LegadoTheme.composeEngine == ComposeEngine.Coui -> CouiMenuDefaults.style().colors.container
                else -> LegadoTheme.colorScheme.surfaceContainerLow
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = onDismissRequest,
                modifier = modifier,
                shape = shape,
                tonalElevation = if (flatUi) 0.dp else 3.dp,
                shadowElevation = if (flatUi) 0.dp else shadowElevation,
                border = null,
                containerColor = resolvedContainerColor,
            ) {
                ProvideAppDensity {
                    MaterialExpressiveTheme(
                        colorScheme = colorScheme,
                        typography = MaterialTheme.typography,
                        motionScheme = if (LegadoTheme.isWenku8) io.legado.app.core.designsystem.wenku8.effects.Wenku8MotionScheme else MotionScheme.expressive(),
                        shapes = MaterialTheme.shapes
                    ) {
                        LazyMenuViewport(menuWidth, viewportHeight) {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(verticalSpacing)) {
                                content(onDismissRequest)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun defaultRoundDropdownShape(): Shape =
    if (LegadoTheme.composeEngine == ComposeEngine.Coui) CouiMenuDefaults.shape
    else MaterialTheme.shapes.medium

@Composable
private fun defaultRoundDropdownSpacing(): Dp =
    if (LegadoTheme.isWenku8 || LegadoTheme.composeEngine == ComposeEngine.Coui) 0.dp else 8.dp

// Popup containers may query intrinsic sizes. Answer at the viewport boundary rather than
// forwarding those queries to LazyColumn's SubcomposeLayout. Actual height can still shrink
// for a short menu, and both dimensions remain constrained by the available window space.
//
// 注意：min/max intrinsic 高度都报 maxHeight 是有意的。LazyColumn 的 intrinsic 高度为 0，
// 若这里返回 0，父容器按 intrinsic 约束测量时菜单会变成 0 高度而不可见。代价是当父容器确实
// 用 intrinsic 决定高度时，短菜单会被撑到 maxHeight；走正常 measure 路径（见上面的 measure）
// 时仍会按内容收缩。修改前请同时更新 RoundDropdownMenuLazyTest 的 intrinsic 断言。
@Composable
internal fun LazyMenuViewport(width: Dp, maxHeight: Dp, content: @Composable () -> Unit) {
    val policy = remember(width, maxHeight) {
        object : MeasurePolicy {
            override fun MeasureScope.measure(
                measurables: List<Measurable>, constraints: Constraints,
            ): MeasureResult {
                val widthPx = constraints.constrainWidth(width.roundToPx())
                val heightPx = constraints.constrainHeight(maxHeight.roundToPx())
                val child = measurables.single().measure(
                    constraints.copy(
                        minWidth = widthPx,
                        maxWidth = widthPx,
                        minHeight = 0,
                        maxHeight = heightPx
                    )
                )
                return layout(
                    widthPx,
                    constraints.constrainHeight(child.height)
                ) { child.placeRelative(0, 0) }
            }

            override fun IntrinsicMeasureScope.minIntrinsicWidth(
                measurables: List<IntrinsicMeasurable>,
                height: Int
            ) = width.roundToPx()

            override fun IntrinsicMeasureScope.maxIntrinsicWidth(
                measurables: List<IntrinsicMeasurable>,
                height: Int
            ) = width.roundToPx()

            override fun IntrinsicMeasureScope.minIntrinsicHeight(
                measurables: List<IntrinsicMeasurable>,
                width: Int
            ) = maxHeight.roundToPx()

            override fun IntrinsicMeasureScope.maxIntrinsicHeight(
                measurables: List<IntrinsicMeasurable>,
                width: Int
            ) = maxHeight.roundToPx()
        }
    }
    Layout(content = content, measurePolicy = policy)
}
