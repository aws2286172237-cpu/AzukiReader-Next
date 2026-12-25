package io.legado.app.ui.widget.components.pager

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlin.math.abs

private class PagerFlingPassThroughConnection(
    private val state: PagerState,
    private val delegate: NestedScrollConnection,
    private val orientation: Orientation,
) : NestedScrollConnection {

    private fun Velocity.reverseOnOrientation(): Velocity {
        return if (orientation == Orientation.Horizontal) {
            copy(x = -x, y = 0f)
        } else {
            copy(x = 0f, y = -y)
        }
    }

    private fun isPagerSettled(): Boolean = abs(state.currentPageOffsetFraction) < 0.001f

    override fun onPreScroll(
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        // 水平切页静止时，若当前手势偏纵向（上下滑），绝不截获或偏移水平 Pager，保证立刻顺畅上下滑
        if (orientation == Orientation.Horizontal &&
            isPagerSettled() &&
            abs(available.x) <= abs(available.y) * 1.55f
        ) {
            return Offset.Zero
        }
        return delegate.onPreScroll(available, source)
    }

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset {
        // 子列表已消费纵向滑动，或剩余偏移未明显呈水平意图时，阻止横向余量带动主 Tab 左右漂移
        if (orientation == Orientation.Horizontal &&
            isPagerSettled() &&
            (abs(consumed.y) > 0.5f || abs(available.x) <= abs(available.y) * 1.55f)
        ) {
            return Offset.Zero
        }
        return delegate.onPostScroll(consumed, available, source)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (orientation == Orientation.Horizontal &&
            isPagerSettled() &&
            abs(available.x) <= abs(available.y) * 1.55f
        ) {
            return Velocity.Zero
        }
        return delegate.onPreFling(available)
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        if (orientation == Orientation.Horizontal &&
            isPagerSettled() &&
            (abs(consumed.y) > 50f || abs(available.x) <= abs(available.y) * 1.55f)
        ) {
            return Velocity.Zero
        }
        delegate.onPostFling(consumed, available)
        return consumed.reverseOnOrientation()
    }
}

@Composable
fun rememberPagerFlingPassThroughConnection(
    state: PagerState,
    orientation: Orientation,
): NestedScrollConnection {
    val defaultConnection = PagerDefaults.pageNestedScrollConnection(
        state = state,
        orientation = orientation,
    )
    return remember(state, orientation, defaultConnection) {
        PagerFlingPassThroughConnection(
            state = state,
            delegate = defaultConnection,
            orientation = orientation,
        )
    }
}
