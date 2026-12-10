package io.legado.app.ui.util

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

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
 * 当前这一屏是否真的可交互。
 *
 * Nav3 的每个 NavEntry 都带着自己的 lifecycle，通过 [LocalLifecycleOwner] 暴露给内容；
 * 主页 pager 里的单页也是同一套。转场开始时离场页会掉到 STARTED 以下，只有
 * RESUMED 的页面才算「转场动画已经结束、可以接受点击」。
 */
@Composable
private fun rememberInteractiveState(): State<Boolean> {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val interactive = remember(lifecycle) {
        mutableStateOf(lifecycle.currentState == Lifecycle.State.RESUMED)
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, _ ->
            interactive.value = lifecycle.currentState == Lifecycle.State.RESUMED
        }
        lifecycle.addObserver(observer)
        interactive.value = lifecycle.currentState == Lifecycle.State.RESUMED
        onDispose { lifecycle.removeObserver(observer) }
    }
    return interactive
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