package io.legado.app.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset

/**
 * 全 App 统一轻量动效规范。
 *
 * 所有动画均工作在 GPU 友好的 `graphicsLayer`（平移 / 缩放 / 透明度），
 * 不做布局重测、不触发共享元素投影错位，兼顾顺滑手感与 60/120Hz 零掉帧。
 */
object AppMotion {

    /** 页面 / 书籍打开进入时长（ms）。 */
    const val PAGE_ENTER_MS = 240

    /** 页面 / 书籍返回退出时长（ms）。 */
    const val PAGE_EXIT_MS = 220

    /** 底部 Tab 与内容切换时长（ms）。 */
    const val TAB_SWITCH_MS = 150

    /** 阅读页顶栏 / 底栏菜单滑入滑出时长（ms）。 */
    const val READER_MENU_MS = 200

    /** 卡片 / 按钮按压缩放比例。 */
    const val PRESS_SCALE = 0.97f

    /** Tab 选中图标微缩放起始比例（0.92f -> 1.0f）。 */
    const val TAB_ICON_BOUNCE_FROM = 0.92f

    /** 页面轻阻尼弹簧：干脆、无长尾巴。 */
    fun <T> pageSpring(visibilityThreshold: T? = null): FiniteAnimationSpec<T> = spring(
        dampingRatio = 0.88f,
        stiffness = 420f,
        visibilityThreshold = visibilityThreshold,
    )

    /** Tab 切换 150ms 干净 Crossfade 曲线。 */
    fun <T> tabCrossfadeSpec(): FiniteAnimationSpec<T> = tween(
        durationMillis = TAB_SWITCH_MS,
        easing = FastOutSlowInEasing,
    )

    /** 底部主 Tab 横滑/点击切页连贯轻阻尼弹簧：顺滑无回弹拖尾。 */
    fun tabPagerSpring(): FiniteAnimationSpec<Float> = spring(
        dampingRatio = 0.90f,
        stiffness = 380f,
    )

    /** 列表/网格排序、增删、切组时的元素位移动画曲线。 */
    fun itemPlacementSpec(): FiniteAnimationSpec<IntOffset> = spring(
        dampingRatio = 0.88f,
        stiffness = 420f,
    )

    /** 视图布局/分类内容切换的连贯轻缩放淡入淡出过渡（纯 GPU 图层）。 */
    fun layoutSwitchTransform(): ContentTransform {
        val enter = fadeIn(tween(185, easing = FastOutSlowInEasing)) +
            scaleIn(
                initialScale = 0.975f,
                animationSpec = tween(185, easing = FastOutSlowInEasing),
            )
        val exit = fadeOut(tween(115, easing = FastOutSlowInEasing))
        return enter togetherWith exit
    }

    /** 按压微缩回弹曲线。 */
    fun pressSpring(): FiniteAnimationSpec<Float> = spring(
        dampingRatio = 0.85f,
        stiffness = 520f,
    )

    /**
     * 书籍打开 / 返回过渡动画：220~240ms 轻滑 + 淡入淡出。
     *
     * 不依赖共享元素坐标，从 3D 书架或普通书架打开/返回均平滑自然，绝不出现封面分离漂浮。
     */
    fun bookOpenTransform(
        forward: Boolean,
        motionEnabled: Boolean = true,
    ): ContentTransform {
        if (!motionEnabled) {
            return EnterTransition.None togetherWith ExitTransition.None
        }
        return if (forward) {
            val enter = slideInHorizontally(
                animationSpec = tween(PAGE_ENTER_MS, easing = FastOutSlowInEasing),
                initialOffsetX = { fullWidth -> fullWidth / 10 },
            ) + fadeIn(tween(PAGE_ENTER_MS, easing = FastOutSlowInEasing))
            val exit = fadeOut(
                animationSpec = tween(PAGE_ENTER_MS, easing = FastOutSlowInEasing),
                targetAlpha = 0.96f,
            )
            (enter togetherWith exit).apply { targetContentZIndex = 1f }
        } else {
            val enter = fadeIn(
                animationSpec = tween(PAGE_EXIT_MS, easing = FastOutSlowInEasing),
                initialAlpha = 0.96f,
            )
            val exit = slideOutHorizontally(
                animationSpec = tween(PAGE_EXIT_MS, easing = FastOutSlowInEasing),
                targetOffsetX = { fullWidth -> fullWidth / 10 },
            ) + fadeOut(tween(PAGE_EXIT_MS, easing = FastOutSlowInEasing))
            (enter togetherWith exit).apply { targetContentZIndex = -1f }
        }
    }

    /** 阅读页顶栏菜单：200ms 向下滑入 + 淡入。 */
    fun readerTopEnter(): EnterTransition =
        slideInVertically(
            animationSpec = tween(READER_MENU_MS, easing = FastOutSlowInEasing),
            initialOffsetY = { -it },
        ) + fadeIn(tween(READER_MENU_MS, easing = FastOutSlowInEasing))

    /** 阅读页顶栏菜单：200ms 向上滑出 + 淡出。 */
    fun readerTopExit(): ExitTransition =
        slideOutVertically(
            animationSpec = tween(READER_MENU_MS, easing = FastOutSlowInEasing),
            targetOffsetY = { -it },
        ) + fadeOut(tween(READER_MENU_MS - 20, easing = FastOutSlowInEasing))

    /** 阅读页底栏菜单：200ms 向上滑入 + 淡入。 */
    fun readerBottomEnter(): EnterTransition =
        slideInVertically(
            animationSpec = tween(READER_MENU_MS, easing = FastOutSlowInEasing),
            initialOffsetY = { it },
        ) + fadeIn(tween(READER_MENU_MS, easing = FastOutSlowInEasing))

    /** 阅读页底栏菜单：200ms 向下滑出 + 淡出。 */
    fun readerBottomExit(): ExitTransition =
        slideOutVertically(
            animationSpec = tween(READER_MENU_MS, easing = FastOutSlowInEasing),
            targetOffsetY = { it },
        ) + fadeOut(tween(READER_MENU_MS - 20, easing = FastOutSlowInEasing))
}

/**
 * 卡片 / 按钮按压轻缩回弹（`1.0f -> 0.97f -> 1.0f`），纯 `graphicsLayer` 无布局开销。
 */
@Composable
fun Modifier.appPressScale(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = AppMotion.PRESS_SCALE,
): Modifier {
    if (!enabled) return this
    val pressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = AppMotion.pressSpring(),
        label = "appPressScale",
    )
    return graphicsLayer {
        val s = scaleState.value
        scaleX = s
        scaleY = s
    }
}

/**
 * 底部 Tab 图标选中弹性微缩放（`0.92f -> 1.0f`），纯 `graphicsLayer` 反馈。
 */
@Composable
fun Modifier.appTabIconBounce(selected: Boolean): Modifier {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(selected) {
        if (selected) {
            scale.snapTo(AppMotion.TAB_ICON_BOUNCE_FROM)
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 460f),
            )
        } else {
            scale.snapTo(1f)
        }
    }
    return graphicsLayer {
        val current = scale.value
        scaleX = current
        scaleY = current
    }
}
