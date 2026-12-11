package io.legado.app.ui.widget.components.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import io.legado.app.core.designsystem.wenku8.chrome.Wenku8Motion
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.ui.theme.AppMotion
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.theme.LocalFlatUiEnabled
import io.legado.app.ui.widget.components.AppSlider

@Composable
fun ReaderMenuDismissLayer(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dismissLabel = stringResource(R.string.a11y_close_read_menu)
    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut()) {
        Box(
            modifier
                .fillMaxSize()
                .semantics { contentDescription = dismissLabel }
                .clickable(
                    role = Role.Button,
                    onClickLabel = dismissLabel,
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onDismiss,
                )
        )
    }
}

@Composable
fun BoxScope.ReaderMenuAnimatedTop(
    visible: Boolean,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = AppMotion.readerTopEnter(),
        exit = AppMotion.readerTopExit(),
        modifier = Modifier.align(Alignment.TopCenter),
        content = { content() },
    )
}

@Composable
fun BoxScope.ReaderMenuAnimatedBottom(
    visible: Boolean,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = AppMotion.readerBottomEnter(),
        exit = AppMotion.readerBottomExit(),
        modifier = Modifier.align(Alignment.BottomCenter),
        content = { content() },
    )
}

@Composable
fun DefaultReaderMenuTopSurface(content: @Composable () -> Unit) {
    val flatUi = LocalFlatUiEnabled.current
    Surface(
        color = LegadoTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = if (flatUi) androidx.compose.foundation.BorderStroke(
            0.5.dp,
            LegadoTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        ) else null,
        content = content,
    )
}

@Composable
fun DefaultReaderMenuBottomSurface(content: @Composable () -> Unit) {
    val flatUi = LocalFlatUiEnabled.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        shape = RoundedCornerShape(if (LegadoTheme.isWenku8) 12.dp else 32.dp),
        color = LegadoTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = androidx.compose.foundation.BorderStroke(
            if (flatUi) 0.5.dp else 1.dp,
            LegadoTheme.colorScheme.outlineVariant,
        ),
        content = content,
    )
}

@Stable
data class ReaderMenuAction(
    val icon: ImageVector,
    val description: String,
    val onLongClick: (() -> Unit)? = null,
    val onClick: () -> Unit,
)

@Composable
fun ReaderMenuSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    accessibilityLabel: String? = null,
    accessibilityValue: String? = null,
) {
    AppSlider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.padding(horizontal = 5.dp),
        enabled = enabled,
        valueRange = valueRange,
        steps = steps,
        onValueChangeFinished = onValueChangeFinished,
        accessibilityLabel = accessibilityLabel,
        accessibilityValue = accessibilityValue,
    )
}
