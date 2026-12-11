package io.legado.app.ui.util

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay

/**
 * 导航防抖锁：点击的最后一道保险。
 *
 * Compose 的转场动画里，正在离场的那一屏还留在组合树里、并且常常盖在上一层之上，
 * 点击落点会被它先吃掉。这里的锁管的是「已经发起跳转、转场还没收尾」这段时间：
 * 距上一次成功跳转不足 [THROTTLE_MILLIS] 的点击一律丢弃，避免同一次点击被两屏都响应。
 */
object NavigationThrottle {

    /**
     * 至少 350ms：比一次短转场的收尾更长，能吃掉动画期间的连点；
     * 又短到用户等完一屏退场后顺手再点一下不会被吞掉。
     */
    const val THROTTLE_MILLIS = 350L

    private var lastNavigationUptimeMillis = 0L

    /** 放行一次跳转并记下时间戳；[uptimeMillis] 只给测试注入时钟用。 */
    fun tryAcquire(uptimeMillis: Long = SystemClock.uptimeMillis()): Boolean {
        if (uptimeMillis - lastNavigationUptimeMillis < THROTTLE_MILLIS) return false
        lastNavigationUptimeMillis = uptimeMillis
        return true
    }

    /** 清空节流锁（单元测试与页面重建时用）。 */
    fun reset() {
        lastNavigationUptimeMillis = 0L
    }
}

/**
 * 生命周期信号之外的兜底时长。
 *
 * Nav3 在转场**完全结束**后才把下层 NavEntry 升回 RESUMED。如果转场尾巴被拉长
 * （spring 收敛、预测性返回收尾、共享元素动画…），用户看到页面已经回来、点下去却没反应。
 * 所以非 RESUMED 超过这个时长就放行：此时真正在离场的那一屏早已离开组合树，
 * 不会再把点击翻译成别的页面上的动作。
 *
 * 取值比返回转场（[NAV_POP_DURATION_MILLIS] = 200ms）略长，正常返回走不到这条路径；
 * 它只在信号滞后时接管，不会掩盖「页面确实还没回来」的情况。
 */
private const val RESUMED_FALLBACK_MILLIS = 320L

/**
 * 当前这一屏是否真的可交互。
 *
 * Nav3 的每个 NavEntry 都带着自己的 lifecycle，通过 [LocalLifecycleOwner] 暴露给内容；
 * 主页 pager 里的单页也是同一套。转场开始时离场页会掉到 STARTED 以下，只有
 * RESUMED 的页面才算「转场动画已经结束、可以接受点击」。
 *
 * 但 RESUMED 是**必要条件而非充分条件**：信号本身可能滞后（见 [RESUMED_FALLBACK_MILLIS]），
 * 所以这里给出一条超时放行通道，避免出现「视觉上已返回、实际点不动」的假死。
 */
@Composable
private fun rememberInteractiveState(): State<Boolean> {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val resumed = remember(lifecycle) {
        mutableStateOf(lifecycle.currentState == Lifecycle.State.RESUMED)
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, _ ->
            resumed.value = lifecycle.currentState == Lifecycle.State.RESUMED
        }
        lifecycle.addObserver(observer)
        resumed.value = lifecycle.currentState == Lifecycle.State.RESUMED
        onDispose { lifecycle.removeObserver(observer) }
    }

    // RESUMED 立即放行；掉出 RESUMED 后开始计时，超时即视为「动画已收尾、信号没跟上」。
    val fallbackAllowed = remember(resumed) { mutableStateOf(resumed.value) }
    LaunchedEffect(resumed.value) {
        if (resumed.value) {
            fallbackAllowed.value = true
        } else {
            fallbackAllowed.value = false
            delay(RESUMED_FALLBACK_MILLIS)
            fallbackAllowed.value = true
        }
    }

    return remember(resumed, fallbackAllowed) {
        derivedStateOf { resumed.value || fallbackAllowed.value }
    }
}

/** [rememberInteractiveState] 的布尔投影，用于把 `enabled = isInteractive` 交给列表项。 */
@Composable
fun rememberInteractiveLifecycle(): Boolean = rememberInteractiveState().value

/**
 * 安全跳转开关：[rememberInteractiveLifecycle] 与 [NavigationThrottle] 的组合。
 *
 * 用法：把点击入口包一层，`allowNavigation()` 返回 true 才真正发起跳转；
 * 返回 true 的同时时间戳已经被写进节流锁，所以同一次点击不会连着触发两次导航。
 * 返回的 lambda 在重组之间保持同一实例，`LaunchedEffect` 里捕获它也不会读到过期状态。
 */
@Composable
fun rememberGuardedNavigation(): () -> Boolean {
    val interactive = rememberInteractiveState()
    // 以 State 实例为 key：宿主 lifecycle 换绑（新页面复用同一槽位）时重新绑定，
    // 值变化不影响实例，所以返回的 lambda 在同一页面内保持同一实例，
    // 被 LaunchedEffect 捕获也不会读到过期状态。
    return remember(interactive) {
        { interactive.value && NavigationThrottle.tryAcquire() }
    }
}